package com.proyecto.servicios.service.onboarding.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.model.response.onboarding.SesionActivaDTO;
import com.proyecto.servicios.service.onboarding.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionServiceImpl implements SessionService {

    private static final String KEY_PREFIX = "session:active:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${jwt.expiration-ms:3600000}")
    private long expirationMs;

    @Override
    public void registrarSesion(String correo, String token, String dispositivo) {
        String key = KEY_PREFIX + correo;
        Map<String, String> payload = new HashMap<>();
        payload.put("token", token);
        payload.put("dispositivo", dispositivo);
        payload.put("fechaInicio", Instant.now().toString());

        try {
            String json = objectMapper.writeValueAsString(payload);
            redisTemplate.opsForValue().set(key, json, Duration.ofMillis(expirationMs));
            log.info("Sesion registrada en Redis para: {}", correo);
        } catch (JsonProcessingException e) {
            log.error("Error al serializar sesion para Redis: {}", e.getMessage());
        }
    }

    @Override
    public SesionActivaDTO obtenerSesionActiva(String correo) {
        String key = KEY_PREFIX + correo;
        String json = redisTemplate.opsForValue().get(key);
        if (json == null) {
            return null;
        }
        try {
            Map<?, ?> payload = objectMapper.readValue(json, Map.class);
            return SesionActivaDTO.builder()
                    .dispositivo((String) payload.get("dispositivo"))
                    .fechaInicio((String) payload.get("fechaInicio"))
                    .mensaje("Ya existe una sesion activa desde " + payload.get("dispositivo"))
                    .build();
        } catch (JsonProcessingException e) {
            log.error("Error al deserializar sesion de Redis: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public void revocarSesion(String correo) {
        String key = KEY_PREFIX + correo;
        redisTemplate.delete(key);
        log.info("Sesion revocada en Redis para: {}", correo);
    }

    @Override
    public boolean esTokenActivo(String correo, String token) {
        String key = KEY_PREFIX + correo;
        String json = redisTemplate.opsForValue().get(key);
        if (json == null) {
            return false;
        }
        try {
            Map<?, ?> payload = objectMapper.readValue(json, Map.class);
            String storedToken = (String) payload.get("token");
            return token.equals(storedToken);
        } catch (JsonProcessingException e) {
            log.error("Error al verificar token en Redis: {}", e.getMessage());
            return false;
        }
    }
}

