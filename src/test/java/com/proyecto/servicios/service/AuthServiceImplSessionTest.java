package com.proyecto.servicios.service;

import com.proyecto.servicios.config.JwtUtil;
import com.proyecto.servicios.entity.onboarding.Cliente;
import com.proyecto.servicios.entity.onboarding.Usuario;
import com.proyecto.servicios.exception.onboarding.CredencialesInvalidasException;
import com.proyecto.servicios.exception.onboarding.SesionConflictoException;
import com.proyecto.servicios.model.request.onboarding.LoginRequestDTO;
import com.proyecto.servicios.model.response.onboarding.LoginResponseDTO;
import com.proyecto.servicios.model.response.onboarding.SesionActivaDTO;
import com.proyecto.servicios.repository.onboarding.ClienteRepository;
import com.proyecto.servicios.repository.onboarding.UsuarioRepository;
import com.proyecto.servicios.service.onboarding.SessionService;
import com.proyecto.servicios.service.onboarding.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplSessionTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private com.proyecto.servicios.repository.onboarding.CuentaRepository cuentaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private SessionService sessionService;

    @Mock
    private TwoFactorOtpService twoFactorOtpService;

    @InjectMocks
    private AuthServiceImpl authService;

    private Usuario usuario;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder()
                .idUsuario(1L)
                .correoElectronico("test@example.com")
                .password("encoded_pass")
                .activo(true)
                .build();

        cliente = Cliente.builder()
                .idCliente(10L)
                .usuario(usuario)
                .build();
    }

    @Test
    void testLogin_ExitosoSinSesionPrevia() {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setCorreoElectronico("test@example.com");
        dto.setPassword("raw_pass");
        dto.setDispositivo("WEB");
        dto.setForzarCierre(false);
        dto.setCodigoOtp("123456");

        when(usuarioRepository.findByCorreoElectronico("test@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("raw_pass", "encoded_pass")).thenReturn(true);
        when(twoFactorOtpService.validarOtpLogin("test@example.com", "123456")).thenReturn(true);
        when(sessionService.obtenerSesionActiva("test@example.com")).thenReturn(null);
        when(clienteRepository.findByCorreo("test@example.com")).thenReturn(Optional.of(cliente));
        when(jwtUtil.generarToken(eq("test@example.com"), anyString())).thenReturn("mock-token-jwt");

        LoginResponseDTO response = authService.login(dto);

        assertNotNull(response);
        assertEquals("mock-token-jwt", response.getToken());
        assertEquals("WEB", response.getDispositivo());
        verify(sessionService).registrarSesion("test@example.com", "mock-token-jwt", "WEB");
    }

    @Test
    void testLogin_ConflictoSesionActiva_SinForzarCierre() {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setCorreoElectronico("test@example.com");
        dto.setPassword("raw_pass");
        dto.setDispositivo("MOBILE");
        dto.setForzarCierre(false);

        when(usuarioRepository.findByCorreoElectronico("test@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("raw_pass", "encoded_pass")).thenReturn(true);

        SesionActivaDTO sesionExistente = SesionActivaDTO.builder()
                .dispositivo("WEB")
                .fechaInicio("2026-11-09T17:00:00Z")
                .mensaje("Ya existe una sesion activa desde WEB")
                .build();
        when(sessionService.obtenerSesionActiva("test@example.com")).thenReturn(sesionExistente);

        SesionConflictoException exception = assertThrows(SesionConflictoException.class, () ->
                authService.login(dto));

        assertNotNull(exception.getSesionActiva());
        assertEquals("WEB", exception.getSesionActiva().getDispositivo());
        verify(sessionService, never()).registrarSesion(any(), any(), any());
    }

    @Test
    void testLogin_ConflictoSesionActiva_ConForzarCierre() {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setCorreoElectronico("test@example.com");
        dto.setPassword("raw_pass");
        dto.setDispositivo("MOBILE");
        dto.setForzarCierre(true);
        dto.setCodigoOtp("654321");

        when(usuarioRepository.findByCorreoElectronico("test@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("raw_pass", "encoded_pass")).thenReturn(true);
        when(twoFactorOtpService.validarOtpLogin("test@example.com", "654321")).thenReturn(true);

        SesionActivaDTO sesionExistente = SesionActivaDTO.builder()
                .dispositivo("WEB")
                .fechaInicio("2026-11-09T17:00:00Z")
                .mensaje("Ya existe una sesion activa desde WEB")
                .build();
        when(sessionService.obtenerSesionActiva("test@example.com")).thenReturn(sesionExistente);
        when(clienteRepository.findByCorreo("test@example.com")).thenReturn(Optional.of(cliente));
        when(jwtUtil.generarToken(eq("test@example.com"), anyString())).thenReturn("new-jwt-token");

        LoginResponseDTO response = authService.login(dto);

        assertNotNull(response);
        assertEquals("MOBILE", response.getDispositivo());
        verify(sessionService).revocarSesion("test@example.com");
        verify(sessionService).registrarSesion("test@example.com", "new-jwt-token", "MOBILE");
    }

    @Test
    void testLogout() {
        authService.logout("test@example.com");
        verify(sessionService).revocarSesion("test@example.com");
    }
}

