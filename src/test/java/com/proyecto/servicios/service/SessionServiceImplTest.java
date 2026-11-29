package com.proyecto.servicios.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.model.response.onboarding.SesionActivaDTO;
import com.proyecto.servicios.service.onboarding.impl.SessionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SessionServiceImplTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ObjectMapper objectMapper;

    @InjectMocks
    private SessionServiceImpl sessionService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        ReflectionTestUtils.setField(sessionService, "objectMapper", objectMapper);
        ReflectionTestUtils.setField(sessionService, "expirationMs", 3600000L);
    }

    @Test
    void testRegistrarSesion() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        sessionService.registrarSesion("user@test.com", "jwt-token-123", "WEB");

        verify(valueOperations).set(eq("session:active:user@test.com"), any(String.class), any(Duration.class));
    }

    @Test
    void testObtenerSesionActiva_Existe() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        String json = "{\"token\":\"jwt-token-123\",\"dispositivo\":\"MOBILE\",\"fechaInicio\":\"2026-11-09T18:00:00Z\"}";
        when(valueOperations.get("session:active:user@test.com")).thenReturn(json);

        SesionActivaDTO sesion = sessionService.obtenerSesionActiva("user@test.com");

        assertNotNull(sesion);
        assertEquals("MOBILE", sesion.getDispositivo());
        assertTrue(sesion.getMensaje().contains("MOBILE"));
    }

    @Test
    void testObtenerSesionActiva_NoExiste() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("session:active:user@test.com")).thenReturn(null);

        SesionActivaDTO sesion = sessionService.obtenerSesionActiva("user@test.com");

        assertNull(sesion);
    }

    @Test
    void testRevocarSesion() {
        sessionService.revocarSesion("user@test.com");

        verify(redisTemplate).delete("session:active:user@test.com");
    }

    @Test
    void testEsTokenActivo_Coincide() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        String json = "{\"token\":\"jwt-token-123\",\"dispositivo\":\"WEB\"}";
        when(valueOperations.get("session:active:user@test.com")).thenReturn(json);

        boolean activo = sessionService.esTokenActivo("user@test.com", "jwt-token-123");

        assertTrue(activo);
    }

    @Test
    void testEsTokenActivo_NoCoincide() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        String json = "{\"token\":\"jwt-token-123\",\"dispositivo\":\"WEB\"}";
        when(valueOperations.get("session:active:user@test.com")).thenReturn(json);

        boolean activo = sessionService.esTokenActivo("user@test.com", "otro-token");

        assertFalse(activo);
    }

    @Test
    void testEsTokenActivo_SinSesionEnRedis() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("session:active:user@test.com")).thenReturn(null);

        boolean activo = sessionService.esTokenActivo("user@test.com", "jwt-token-123");

        assertFalse(activo);
    }
}

