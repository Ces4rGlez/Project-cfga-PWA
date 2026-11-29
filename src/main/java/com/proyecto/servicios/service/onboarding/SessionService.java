package com.proyecto.servicios.service.onboarding;

import com.proyecto.servicios.model.response.onboarding.SesionActivaDTO;

public interface SessionService {
    void registrarSesion(String correo, String token, String dispositivo);
    SesionActivaDTO obtenerSesionActiva(String correo);
    void revocarSesion(String correo);
    boolean esTokenActivo(String correo, String token);
}

