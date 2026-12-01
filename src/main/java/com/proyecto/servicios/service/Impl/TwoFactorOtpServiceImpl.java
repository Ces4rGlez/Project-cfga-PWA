package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.onboarding.Cliente;
import com.proyecto.servicios.entity.onboarding.Cuenta;
import com.proyecto.servicios.entity.onboarding.Usuario;
import com.proyecto.servicios.model.request.gestopago.OtpRequestDTO;
import com.proyecto.servicios.model.response.gestopago.OtpResponseDTO;
import com.proyecto.servicios.repository.onboarding.CuentaRepository;
import com.proyecto.servicios.service.EmailService;
import com.proyecto.servicios.service.TwoFactorOtpService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class TwoFactorOtpServiceImpl implements TwoFactorOtpService {

    private final CuentaRepository cuentaRepository;
    private final StringRedisTemplate redisTemplate;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private static final String REDIS_OTP_PREFIX = "gestopago:2fa:otp:";
    private static final String REDIS_PIN_ATTEMPTS_PREFIX = "gestopago:2fa:pin:attempts:";
    private static final String REDIS_PIN_BLOCK_PREFIX = "gestopago:2fa:pin:blocked:";

    private static final long OTP_EXPIRATION_MINUTES = 5;
    private static final int MAX_PIN_ATTEMPTS = 5;
    private static final long PIN_LOCKOUT_MINUTES = 30;

    private final SecureRandom secureRandom = new SecureRandom();

    private static class OtpMemoryEntry {
        final String code;
        final Instant expiresAt;

        OtpMemoryEntry(String code, Instant expiresAt) {
            this.code = code;
            this.expiresAt = expiresAt;
        }

        boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    private static class MemoryBlockEntry {
        final int attempts;
        final Instant blockedUntil;

        MemoryBlockEntry(int attempts, Instant blockedUntil) {
            this.attempts = attempts;
            this.blockedUntil = blockedUntil;
        }

        boolean isBlocked() {
            return blockedUntil != null && Instant.now().isBefore(blockedUntil);
        }
    }

    private final Map<String, OtpMemoryEntry> memoryFallback = new ConcurrentHashMap<>();
    private final Map<String, MemoryBlockEntry> memoryPinBlock = new ConcurrentHashMap<>();

    private boolean isPinBlocked(String numeroCuenta) {
        String blockKey = REDIS_PIN_BLOCK_PREFIX + numeroCuenta;
        try {
            String blocked = redisTemplate.opsForValue().get(blockKey);
            if (blocked != null) {
                return true;
            }
        } catch (Exception e) {
            log.warn("Error consultando bloqueo PIN en Redis: {}", e.getMessage());
        }

        MemoryBlockEntry entry = memoryPinBlock.get(numeroCuenta);
        return entry != null && entry.isBlocked();
    }

    private long getRemainingBlockMinutes(String numeroCuenta) {
        String blockKey = REDIS_PIN_BLOCK_PREFIX + numeroCuenta;
        try {
            Long expireSeconds = redisTemplate.getExpire(blockKey, TimeUnit.SECONDS);
            if (expireSeconds != null && expireSeconds > 0) {
                return Math.max(1, (expireSeconds + 59) / 60);
            }
        } catch (Exception e) {
            log.warn("Error consultando expiracion de bloqueo PIN en Redis: {}", e.getMessage());
        }

        MemoryBlockEntry entry = memoryPinBlock.get(numeroCuenta);
        if (entry != null && entry.isBlocked()) {
            long seconds = Instant.now().until(entry.blockedUntil, java.time.temporal.ChronoUnit.SECONDS);
            return Math.max(1, (seconds + 59) / 60);
        }
        return PIN_LOCKOUT_MINUTES;
    }

    private int recordPinFailure(String numeroCuenta) {
        String attemptsKey = REDIS_PIN_ATTEMPTS_PREFIX + numeroCuenta;
        String blockKey = REDIS_PIN_BLOCK_PREFIX + numeroCuenta;
        int currentAttempts = 1;

        try {
            Long count = redisTemplate.opsForValue().increment(attemptsKey);
            if (count != null) {
                currentAttempts = count.intValue();
                redisTemplate.expire(attemptsKey, PIN_LOCKOUT_MINUTES, TimeUnit.MINUTES);
            }

            if (currentAttempts >= MAX_PIN_ATTEMPTS) {
                redisTemplate.opsForValue().set(blockKey, "BLOCKED", PIN_LOCKOUT_MINUTES, TimeUnit.MINUTES);
                redisTemplate.delete(attemptsKey);
            }
        } catch (Exception e) {
            log.warn("Error registrando intento fallido en Redis: {}", e.getMessage());
            MemoryBlockEntry prev = memoryPinBlock.get(numeroCuenta);
            int prevAttempts = prev != null ? prev.attempts : 0;
            currentAttempts = prevAttempts + 1;
            Instant blockedUntil = currentAttempts >= MAX_PIN_ATTEMPTS
                    ? Instant.now().plusSeconds(PIN_LOCKOUT_MINUTES * 60)
                    : null;
            memoryPinBlock.put(numeroCuenta, new MemoryBlockEntry(currentAttempts, blockedUntil));
        }

        return currentAttempts;
    }

    private void resetPinFailures(String numeroCuenta) {
        String attemptsKey = REDIS_PIN_ATTEMPTS_PREFIX + numeroCuenta;
        String blockKey = REDIS_PIN_BLOCK_PREFIX + numeroCuenta;
        try {
            redisTemplate.delete(attemptsKey);
            redisTemplate.delete(blockKey);
        } catch (Exception e) {
            log.warn("Error limpiando intentos fallidos en Redis: {}", e.getMessage());
        }
        memoryPinBlock.remove(numeroCuenta);
    }

    @Override
    public OtpResponseDTO generarOtp(OtpRequestDTO request) {
        log.info("Solicitud de generacion de OTP 2FA para cuenta={}", request.getNumeroCuenta());

        Cuenta cuenta = cuentaRepository.findByNumeroCuenta(request.getNumeroCuenta())
                .orElse(null);

        if (cuenta == null) {
            return OtpResponseDTO.builder()
                    .exitoso(false)
                    .mensaje("No se encontro la cuenta bancaria: " + request.getNumeroCuenta())
                    .build();
        }

        if (!"ACTIVA".equalsIgnoreCase(cuenta.getEstatus())) {
            return OtpResponseDTO.builder()
                    .exitoso(false)
                    .mensaje("La cuenta bancaria no esta activa (estatus: " + cuenta.getEstatus() + ")")
                    .build();
        }

        Cliente cliente = cuenta.getCliente();
        Usuario usuario = cliente != null ? cliente.getUsuario() : null;

        if (usuario == null || !Boolean.TRUE.equals(usuario.getActivo())) {
            return OtpResponseDTO.builder()
                    .exitoso(false)
                    .mensaje("El usuario asociado a la cuenta no esta activo")
                    .build();
        }

        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            String correoAutenticado = auth.getName();
            if (correoAutenticado != null && usuario.getCorreoElectronico() != null
                    && !correoAutenticado.equalsIgnoreCase(usuario.getCorreoElectronico())) {
                return OtpResponseDTO.builder()
                        .exitoso(false)
                        .mensaje("No tiene autorizacion para solicitar codigos de seguridad para esta cuenta bancaria")
                        .build();
            }
        }

        if (isPinBlocked(cuenta.getNumeroCuenta())) {
            long remaining = getRemainingBlockMinutes(cuenta.getNumeroCuenta());
            return OtpResponseDTO.builder()
                    .exitoso(false)
                    .mensaje("Ha superado el maximo de 5 intentos fallidos de contrasena o PIN de autorizacion. Podra intentar nuevamente en " + remaining + " minutos por seguridad.")
                    .build();
        }

        if (request.getPinAutorizacion() == null || request.getPinAutorizacion().trim().isEmpty()) {
            return OtpResponseDTO.builder()
                    .exitoso(false)
                    .mensaje("Debe ingresar su contrasena o PIN de autorizacion para solicitar el codigo.")
                    .build();
        }

        if (!passwordEncoder.matches(request.getPinAutorizacion(), usuario.getPassword())) {
            int attempts = recordPinFailure(cuenta.getNumeroCuenta());
            if (attempts >= MAX_PIN_ATTEMPTS) {
                return OtpResponseDTO.builder()
                        .exitoso(false)
                        .mensaje("Ha superado el maximo de 5 intentos fallidos de contrasena o PIN de autorizacion. Podra intentar nuevamente en 30 minutos por seguridad.")
                        .build();
            }
            int remainingAttempts = MAX_PIN_ATTEMPTS - attempts;
            return OtpResponseDTO.builder()
                    .exitoso(false)
                    .mensaje("La contrasena o PIN de autorizacion es incorrecto. Intentos restantes: " + remainingAttempts + ".")
                    .build();
        }

        resetPinFailures(cuenta.getNumeroCuenta());

        int number = secureRandom.nextInt(1_000_000);
        String otp = String.format("%06d", number);

        String redisKey = REDIS_OTP_PREFIX + cuenta.getNumeroCuenta();
        try {
            redisTemplate.opsForValue().set(redisKey, otp, OTP_EXPIRATION_MINUTES, TimeUnit.MINUTES);
            log.info("Codigo OTP 2FA guardado en Redis para cuenta {}: [VALIDO POR {} MIN]",
                    cuenta.getNumeroCuenta(), OTP_EXPIRATION_MINUTES);
        } catch (Exception e) {
            log.warn("Fallo al guardar OTP en Redis. Guardando en memoria de respaldo. Error: {}", e.getMessage());
            memoryFallback.put(cuenta.getNumeroCuenta(),
                    new OtpMemoryEntry(otp, Instant.now().plusSeconds(OTP_EXPIRATION_MINUTES * 60)));
        }

        String correo = usuario.getCorreoElectronico();
        String correoEnmascarado = enmascararCorreo(correo);

        emailService.enviarCodigoOtp(correo, otp, (int) OTP_EXPIRATION_MINUTES);

        return OtpResponseDTO.builder()
                .exitoso(true)
                .mensaje("Codigo de seguridad 2FA enviado al correo " + correoEnmascarado + ". Valido por " + OTP_EXPIRATION_MINUTES + " minutos.")
                .destinatario(correoEnmascarado)
                .vigenciaSegundos(OTP_EXPIRATION_MINUTES * 60)
                .codigoOtpDemo(otp)
                .build();
    }

    @Override
    public boolean validarOtp(String numeroCuenta, String otp) {
        if (numeroCuenta == null || otp == null || otp.trim().isEmpty()) {
            return false;
        }

        String redisKey = REDIS_OTP_PREFIX + numeroCuenta;
        try {
            String savedOtp = redisTemplate.opsForValue().get(redisKey);
            if (savedOtp != null && savedOtp.trim().equals(otp.trim())) {
                return true;
            }
        } catch (Exception e) {
            log.warn("Error consultando Redis para validar OTP. Verificando memoria de respaldo: {}", e.getMessage());
        }

        OtpMemoryEntry entry = memoryFallback.get(numeroCuenta);
        if (entry != null && !entry.isExpired() && entry.code.equals(otp.trim())) {
            return true;
        }

        return false;
    }

    @Override
    public void consumirOtp(String numeroCuenta) {
        if (numeroCuenta == null) return;
        String redisKey = REDIS_OTP_PREFIX + numeroCuenta;
        try {
            redisTemplate.delete(redisKey);
        } catch (Exception e) {
            log.warn("Error eliminando OTP de Redis: {}", e.getMessage());
        }
        memoryFallback.remove(numeroCuenta);
        log.info("Codigo OTP consumido e invalidado para la cuenta {}", numeroCuenta);
    }

    @Override
    public OtpResponseDTO generarOtpLogin(String correoElectronico) {
        if (correoElectronico == null || correoElectronico.trim().isEmpty()) {
            return OtpResponseDTO.builder().exitoso(false).mensaje("Correo inválido").build();
        }

        int number = secureRandom.nextInt(1_000_000);
        String otp = String.format("%06d", number);
        String redisKey = "gestopago:2fa:otp:login:" + correoElectronico.trim().toLowerCase();

        try {
            redisTemplate.opsForValue().set(redisKey, otp, OTP_EXPIRATION_MINUTES, TimeUnit.MINUTES);
            log.info("Codigo OTP 2FA de login guardado en Redis para {}: [VALIDO POR {} MIN]",
                    correoElectronico, OTP_EXPIRATION_MINUTES);
        } catch (Exception e) {
            log.warn("Fallo al guardar OTP login en Redis. Guardando en memoria de respaldo. Error: {}", e.getMessage());
            memoryFallback.put(redisKey,
                    new OtpMemoryEntry(otp, Instant.now().plusSeconds(OTP_EXPIRATION_MINUTES * 60)));
        }

        String correo = correoElectronico.trim();
        String correoEnmascarado = enmascararCorreo(correo);

        emailService.enviarCodigoOtpLogin(correo, otp, (int) OTP_EXPIRATION_MINUTES);

        return OtpResponseDTO.builder()
                .exitoso(true)
                .mensaje("Codigo de seguridad 2FA enviado al correo " + correoEnmascarado + ". Valido por " + OTP_EXPIRATION_MINUTES + " minutos.")
                .destinatario(correoEnmascarado)
                .vigenciaSegundos(OTP_EXPIRATION_MINUTES * 60)
                .codigoOtpDemo(otp)
                .build();
    }

    private static final String BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final String TOTP_SERVER_SALT = "GestoPagoTOTPSecret2026SecureSaltKey";

    @Override
    public String obtenerSecretTotp(String correoElectronico) {
        if (correoElectronico == null || correoElectronico.trim().isEmpty()) {
            return "";
        }
        try {
            javax.crypto.Mac hmacSha256 = javax.crypto.Mac.getInstance("HmacSHA256");
            javax.crypto.spec.SecretKeySpec keySpec = new javax.crypto.spec.SecretKeySpec(
                    TOTP_SERVER_SALT.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
            hmacSha256.init(keySpec);
            byte[] hash = hmacSha256.doFinal(correoElectronico.trim().toLowerCase().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return encodeBase32(hash, 20);
        } catch (Exception e) {
            log.error("Error derivando secret TOTP: {}", e.getMessage());
            return "";
        }
    }

    private String encodeBase32(byte[] data, int length) {
        StringBuilder result = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        int limit = Math.min(data.length, length);
        for (int i = 0; i < limit; i++) {
            buffer = (buffer << 8) | (data[i] & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                bitsLeft -= 5;
                int index = (buffer >> bitsLeft) & 0x1F;
                result.append(BASE32_CHARS.charAt(index));
            }
        }
        if (bitsLeft > 0) {
            int index = (buffer << (5 - bitsLeft)) & 0x1F;
            result.append(BASE32_CHARS.charAt(index));
        }
        return result.toString();
    }

    private byte[] decodeBase32(String base32) {
        String clean = base32.toUpperCase().replaceAll("[^A-Z2-7]", "");
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        int buffer = 0;
        int bitsLeft = 0;
        for (char c : clean.toCharArray()) {
            int val = BASE32_CHARS.indexOf(c);
            if (val < 0) continue;
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                out.write((buffer >> bitsLeft) & 0xFF);
            }
        }
        return out.toByteArray();
    }

    private String generateTotpForStep(byte[] key, long timeStep) {
        try {
            byte[] data = new byte[8];
            long value = timeStep;
            for (int i = 7; i >= 0; i--) {
                data[i] = (byte) (value & 0xFF);
                value >>= 8;
            }
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA1");
            mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);

            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    public boolean validarTotp(String correoElectronico, String codigo) {
        if (correoElectronico == null || codigo == null || codigo.trim().length() != 6) {
            return false;
        }
        String secret = obtenerSecretTotp(correoElectronico);
        if (secret == null || secret.isEmpty()) {
            return false;
        }
        byte[] key = decodeBase32(secret);
        long currentStep = Instant.now().getEpochSecond() / 30;
        for (long step = currentStep - 1; step <= currentStep + 1; step++) {
            String totp = generateTotpForStep(key, step);
            if (totp.equals(codigo.trim())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String generarUriTotp(String correoElectronico) {
        String secret = obtenerSecretTotp(correoElectronico);
        return "otpauth://totp/GestoPago:" + correoElectronico.trim()
                + "?secret=" + secret
                + "&issuer=GestoPago&algorithm=SHA1&digits=6&period=30";
    }

    @Override
    public boolean validarOtpLogin(String correoElectronico, String otp) {
        if (correoElectronico == null || otp == null || otp.trim().isEmpty()) {
            return false;
        }

        if (validarTotp(correoElectronico, otp)) {
            return true;
        }

        String redisKey = "gestopago:2fa:otp:login:" + correoElectronico.trim().toLowerCase();
        try {
            String savedOtp = redisTemplate.opsForValue().get(redisKey);
            if (savedOtp != null && savedOtp.trim().equals(otp.trim())) {
                return true;
            }
        } catch (Exception e) {
            log.warn("Error consultando Redis para validar OTP login: {}", e.getMessage());
        }

        OtpMemoryEntry entry = memoryFallback.get(redisKey);
        if (entry != null && !entry.isExpired() && entry.code.equals(otp.trim())) {
            return true;
        }

        return false;
    }

    @Override
    public void consumirOtpLogin(String correoElectronico) {
        if (correoElectronico == null) return;
        String redisKey = "gestopago:2fa:otp:login:" + correoElectronico.trim().toLowerCase();
        try {
            redisTemplate.delete(redisKey);
        } catch (Exception e) {
            log.warn("Error eliminando OTP login de Redis: {}", e.getMessage());
        }
        memoryFallback.remove(redisKey);
        log.info("Codigo OTP login consumido e invalidado para {}", correoElectronico);
    }

    @Override
    public OtpResponseDTO generarOtpRegistro(String correoElectronico) {
        if (correoElectronico == null || correoElectronico.trim().isEmpty()) {
            return OtpResponseDTO.builder().exitoso(false).mensaje("Correo inválido").build();
        }
        String correo = correoElectronico.trim();
        int number = secureRandom.nextInt(1_000_000);
        String otp = String.format("%06d", number);
        String redisKey = "gestopago:registro:otp:" + correo.toLowerCase();
        long expirationMinutes = 10;

        try {
            redisTemplate.opsForValue().set(redisKey, otp, expirationMinutes, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("Fallo al guardar OTP registro en Redis: {}", e.getMessage());
            memoryFallback.put(redisKey,
                    new OtpMemoryEntry(otp, Instant.now().plusSeconds(expirationMinutes * 60)));
        }

        String correoEnmascarado = enmascararCorreo(correo);
        emailService.enviarCodigoVerificacionRegistro(correo, otp, (int) expirationMinutes);

        return OtpResponseDTO.builder()
                .exitoso(true)
                .mensaje("Código de verificación enviado a " + correoEnmascarado + ". Válido por " + expirationMinutes + " minutos.")
                .destinatario(correoEnmascarado)
                .vigenciaSegundos(expirationMinutes * 60)
                .codigoOtpDemo(otp)
                .build();
    }

    @Override
    public boolean validarOtpRegistro(String correoElectronico, String codigo) {
        if (correoElectronico == null || codigo == null || codigo.trim().isEmpty()) {
            return false;
        }
        String redisKey = "gestopago:registro:otp:" + correoElectronico.trim().toLowerCase();
        boolean valido = false;
        try {
            String savedOtp = redisTemplate.opsForValue().get(redisKey);
            if (savedOtp != null && savedOtp.trim().equals(codigo.trim())) {
                valido = true;
                redisTemplate.delete(redisKey);
            }
        } catch (Exception e) {
            log.warn("Error consultando Redis para validar OTP registro: {}", e.getMessage());
        }

        if (!valido) {
            OtpMemoryEntry entry = memoryFallback.get(redisKey);
            if (entry != null && !entry.isExpired() && entry.code.equals(codigo.trim())) {
                valido = true;
                memoryFallback.remove(redisKey);
            }
        }
        return valido;
    }

    private String enmascararCorreo(String correo) {
        if (correo == null || !correo.contains("@")) {
            return "****";
        }
        String[] partes = correo.split("@");
        String usuario = partes[0];
        String dominio = partes[1];
        if (usuario.length() <= 2) {
            return usuario.charAt(0) + "***@" + dominio;
        }
        return usuario.charAt(0) + "***" + usuario.charAt(usuario.length() - 1) + "@" + dominio;
    }
}
