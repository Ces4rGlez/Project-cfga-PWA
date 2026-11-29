package com.proyecto.servicios.model.response.onboarding;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SesionActivaDTO {
    private String dispositivo;
    private String fechaInicio;
    private String mensaje;
}

