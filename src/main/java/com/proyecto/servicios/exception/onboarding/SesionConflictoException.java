package com.proyecto.servicios.exception.onboarding;

import com.proyecto.servicios.model.response.onboarding.SesionActivaDTO;
import lombok.Getter;

@Getter
public class SesionConflictoException extends RuntimeException {

    private final SesionActivaDTO sesionActiva;

    public SesionConflictoException(SesionActivaDTO sesionActiva) {
        super("Ya existe una sesion activa desde otro dispositivo");
        this.sesionActiva = sesionActiva;
    }
}

