package com.proyecto.servicios.controller.onboarding;

import com.proyecto.servicios.model.request.onboarding.LoginRequestDTO;
import com.proyecto.servicios.model.response.ApiResponse;
import com.proyecto.servicios.model.response.gestopago.OtpResponseDTO;
import com.proyecto.servicios.model.response.onboarding.LoginResponseDTO;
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
