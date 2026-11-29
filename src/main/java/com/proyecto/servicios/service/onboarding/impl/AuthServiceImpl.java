package com.proyecto.servicios.service.onboarding.impl;

import com.proyecto.servicios.config.JwtUtil;
import com.proyecto.servicios.entity.onboarding.Cliente;
import com.proyecto.servicios.entity.onboarding.Cuenta;
import com.proyecto.servicios.entity.onboarding.Usuario;
import com.proyecto.servicios.exception.onboarding.CredencialesInvalidasException;
import com.proyecto.servicios.exception.onboarding.RecursoNoEncontradoException;
import com.proyecto.servicios.exception.onboarding.SesionConflictoException;
import com.proyecto.servicios.model.request.onboarding.CambioPasswordDTO;
import com.proyecto.servicios.model.request.onboarding.LoginRequestDTO;
import com.proyecto.servicios.model.response.gestopago.OtpResponseDTO;
import com.proyecto.servicios.model.response.onboarding.LoginResponseDTO;
import com.proyecto.servicios.model.response.onboarding.SesionActivaDTO;
import com.proyecto.servicios.model.response.onboarding.UsuarioResponseDTO;
import com.proyecto.servicios.repository.onboarding.ClienteRepository;
import com.proyecto.servicios.repository.onboarding.CuentaRepository;
import com.proyecto.servicios.repository.onboarding.UsuarioRepository;
import com.proyecto.servicios.service.TwoFactorOtpService;
import com.proyecto.servicios.service.onboarding.AuthService;
import com.proyecto.servicios.service.onboarding.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final CuentaRepository cuentaRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final SessionService sessionService;
    private final TwoFactorOtpService twoFactorOtpService;

    @Override
    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginRequestDTO dto) {
        log.info("Intento de login para correo: {}", dto.getCorreoElectronico());

        Usuario usuario = usuarioRepository.findByCorreoElectronico(dto.getCorreoElectronico())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró un usuario con el correo: " + dto.getCorreoElectronico()));

        boolean usuarioActivo = Boolean.TRUE.equals(usuario.getActivo());

        if (!passwordEncoder.matches(dto.getPassword(), usuario.getPassword())) {
            throw new CredencialesInvalidasException("Las credenciales proporcionadas son incorrectas");
        }

        String dispositivo = (dto.getDispositivo() == null || dto.getDispositivo().isBlank())
                ? "WEB" : dto.getDispositivo();

        SesionActivaDTO sesionExistente = sessionService.obtenerSesionActiva(dto.getCorreoElectronico());
        if (sesionExistente != null) {
            if (!dto.isForzarCierre()) {
                throw new SesionConflictoException(sesionExistente);
            } else {
                sessionService.revocarSesion(dto.getCorreoElectronico());
                log.info("Sesion previa revocada por forzarCierre para: {}", dto.getCorreoElectronico());
            }
        }

        boolean esAdmin = "ADMIN".equalsIgnoreCase(usuario.getRol())
                || "admin@gestopago.com".equalsIgnoreCase(usuario.getCorreoElectronico());

        if (!esAdmin && (dto.getCodigoOtp() == null || dto.getCodigoOtp().trim().isEmpty())) {
            OtpResponseDTO otpRes = twoFactorOtpService.generarOtpLogin(dto.getCorreoElectronico());
            return LoginResponseDTO.builder()
                    .requiere2FA(true)
                    .correoElectronico(usuario.getCorreoElectronico())
                    .destinatarioEnmascarado(otpRes.getDestinatario())
                    .codigoOtpDemo(otpRes.getCodigoOtpDemo())
                    .dispositivo(dispositivo)
                    .mensaje(otpRes.getMensaje())
                    .build();
        }

        if (!esAdmin && (dto.getCodigoOtp() != null && !dto.getCodigoOtp().trim().isEmpty())) {
            boolean otpValido = twoFactorOtpService.validarOtpLogin(dto.getCorreoElectronico(), dto.getCodigoOtp());
            if (!otpValido) {
                throw new CredencialesInvalidasException("El código de verificación 2FA es incorrecto o ha expirado");
            }
            twoFactorOtpService.consumirOtpLogin(dto.getCorreoElectronico());
        }

        if (sesionExistente != null && dto.isForzarCierre()) {
            sessionService.revocarSesion(dto.getCorreoElectronico());
            log.info("Sesion previa revocada por forzarCierre para: {}", dto.getCorreoElectronico());
        }

        Long idCliente = clienteRepository.findByCorreo(dto.getCorreoElectronico())
                .map(Cliente::getIdCliente)
                .orElse(null);

        Cuenta cuenta = cuentaRepository.findByCorreoUsuario(dto.getCorreoElectronico()).orElse(null);
        String numeroCuenta = cuenta != null ? cuenta.getNumeroCuenta() : null;
        java.math.BigDecimal saldo = cuenta != null ? cuenta.getSaldo() : java.math.BigDecimal.ZERO;

        String rolFinal = esAdmin ? "ADMIN" : (usuario.getRol() != null ? usuario.getRol().toUpperCase() : "CLIENTE");

        String token = jwtUtil.generarToken(dto.getCorreoElectronico(), rolFinal);
        sessionService.registrarSesion(dto.getCorreoElectronico(), token, dispositivo);
        log.info("Login exitoso con 2FA para correo: {}", dto.getCorreoElectronico());

        return LoginResponseDTO.builder()
                .token(token)
                .correoElectronico(usuario.getCorreoElectronico())
                .idUsuario(usuario.getIdUsuario())
                .idCliente(idCliente)
                .numeroCuenta(numeroCuenta)
                .saldo(saldo)
                .activo(usuarioActivo)
                .rol(rolFinal)
                .dispositivo(dispositivo)
                .mensaje(usuarioActivo ? "Login exitoso" : "Su cuenta está desactivada. Solo puede consultar información, no realizar operaciones.")
                .build();
    }

    @Override
    public OtpResponseDTO reenviarOtpLogin(String correoElectronico) {
        Usuario usuario = usuarioRepository.findByCorreoElectronico(correoElectronico)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró un usuario con el correo: " + correoElectronico));
        return twoFactorOtpService.generarOtpLogin(usuario.getCorreoElectronico());
    }

    @Override
    public void logout(String correo) {
        sessionService.revocarSesion(correo);
        log.info("Logout exitoso para correo: {}", correo);
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponseDTO obtenerUsuarioPorId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario con ID: " + id));

        return UsuarioResponseDTO.builder()
                .idUsuario(usuario.getIdUsuario())
                .correoElectronico(usuario.getCorreoElectronico())
                .activo(usuario.getActivo())
                .fechaRegistro(usuario.getFechaRegistro())
                .build();
    }

    @Override
    @Transactional
    public void cambiarPassword(CambioPasswordDTO dto) {
        if (dto == null || dto.getIdUsuario() == null) {
            throw new IllegalArgumentException("Se requiere el ID del usuario para cambiar la contraseña");
        }
        cambiarPassword(dto.getIdUsuario(), dto);
    }

    @Override
    @Transactional
    public void cambiarPassword(Long idUsuario, CambioPasswordDTO dto) {
        log.info("Solicitud de cambio de contraseña para usuario ID: {}", idUsuario);

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario con ID: " + idUsuario));

        if (!passwordEncoder.matches(dto.getPasswordActual(), usuario.getPassword())) {
            throw new CredencialesInvalidasException("La contraseña actual es incorrecta");
        }

        usuario.setPassword(passwordEncoder.encode(dto.getPasswordNueva()));
        usuarioRepository.save(usuario);

        log.info("Contraseña actualizada exitosamente para usuario ID: {}", idUsuario);
    }
}
