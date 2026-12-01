package com.proyecto.servicios.controller.onboarding;

import com.proyecto.servicios.model.request.onboarding.LoginRequestDTO;
import com.proyecto.servicios.model.response.ApiResponse;
import com.proyecto.servicios.model.response.gestopago.OtpResponseDTO;
import com.proyecto.servicios.model.response.onboarding.LoginResponseDTO;
import com.proyecto.servicios.service.TwoFactorOtpService;
import com.proyecto.servicios.service.onboarding.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final TwoFactorOtpService twoFactorOtpService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> login(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request) {

        LoginResponseDTO loginResponse = authService.login(dto);

        ApiResponse<LoginResponseDTO> response = ApiResponse.<LoginResponseDTO>builder()
                .code(1)
                .message(Boolean.TRUE.equals(loginResponse.getRequiere2FA()) ? "2FA requerido" : "Login exitoso")
                .path(request.getRequestURI())
                .data(loginResponse)
                .build();

        if (loginResponse.getToken() != null) {
            ResponseCookie cookie = ResponseCookie.from("gestopago_token", loginResponse.getToken())
                    .httpOnly(true)
                    .secure(false)
                    .path("/")
                    .maxAge(3600)
                    .sameSite("Lax")
                    .build();

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(response);
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login/2fa-verify")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> verify2FaLogin(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request) {

        LoginResponseDTO loginResponse = authService.login(dto);

        ApiResponse<LoginResponseDTO> response = ApiResponse.<LoginResponseDTO>builder()
                .code(1)
                .message("Autenticación 2FA exitosa")
                .path(request.getRequestURI())
                .data(loginResponse)
                .build();

        if (loginResponse.getToken() != null) {
            ResponseCookie cookie = ResponseCookie.from("gestopago_token", loginResponse.getToken())
                    .httpOnly(true)
                    .secure(false)
                    .path("/")
                    .maxAge(3600)
                    .sameSite("Lax")
                    .build();

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(response);
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login/2fa-resend")
    public ResponseEntity<ApiResponse<OtpResponseDTO>> resend2FaLogin(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        String correo = body != null ? body.get("correoElectronico") : null;
        OtpResponseDTO otpRes = authService.reenviarOtpLogin(correo);

        ApiResponse<OtpResponseDTO> response = ApiResponse.<OtpResponseDTO>builder()
                .code(1)
                .message(otpRes.getMensaje())
                .path(request.getRequestURI())
                .data(otpRes)
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login/2fa-totp-setup")
    public ResponseEntity<ApiResponse<Map<String, String>>> setupTotpPost(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {
        String correo = body != null ? body.get("correoElectronico") : null;
        return responderTotpSetup(correo, request);
    }

    @GetMapping("/login/2fa-totp-setup")
    public ResponseEntity<ApiResponse<Map<String, String>>> setupTotpGet(
            @RequestParam(value = "correo", required = false) String correo,
            HttpServletRequest request) {
        return responderTotpSetup(correo, request);
    }

    private ResponseEntity<ApiResponse<Map<String, String>>> responderTotpSetup(String correo, HttpServletRequest request) {
        if (correo == null || correo.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.<Map<String, String>>builder()
                    .code(0)
                    .message("Correo electronico requerido")
                    .path(request.getRequestURI())
                    .build());
        }
        String secret = twoFactorOtpService.obtenerSecretTotp(correo);
        String otpauthUri = twoFactorOtpService.generarUriTotp(correo);
        String qrCodeUrl = "https://api.qrserver.com/v1/create-qr-code/?size=200x200&data="
                + java.net.URLEncoder.encode(otpauthUri, java.nio.charset.StandardCharsets.UTF_8);

        Map<String, String> data = Map.of(
                "secret", secret,
                "otpauthUri", otpauthUri,
                "qrCodeUrl", qrCodeUrl
        );

        return ResponseEntity.ok(ApiResponse.<Map<String, String>>builder()
                .code(1)
                .message("Parametros de Google Authenticator generados")
                .path(request.getRequestURI())
                .data(data)
                .build());
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        Object principal = SecurityContextHolder.getContext().getAuthentication() != null
                ? SecurityContextHolder.getContext().getAuthentication().getPrincipal()
                : null;
        if (principal instanceof String correo) {
            authService.logout(correo);
        }

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .code(1)
                .message("Sesion cerrada exitosamente")
                .path(request.getRequestURI())
                .build();

        ResponseCookie cookie = ResponseCookie.from("gestopago_token", "")
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(response);
    }

    @GetMapping("/session-status")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> checkSessionStatus(HttpServletRequest request) {
        return ResponseEntity.ok(ApiResponse.<java.util.Map<String, Object>>builder()
                .code(1)
                .message("Sesion activa")
                .path(request.getRequestURI())
                .data(java.util.Map.of("activo", true))
                .build());
    }
}
