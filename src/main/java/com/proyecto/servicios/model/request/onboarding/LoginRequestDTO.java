package com.proyecto.servicios.model.request.onboarding;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequestDTO {

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "El correo electrónico no tiene un formato válido")
    @Size(max = 100, message = "El correo electrónico no puede exceder 100 caracteres")
    private String correoElectronico;

    @NotBlank(message = "La contraseña es obligatoria")
    private String password;

    @Pattern(regexp = "WEB|MOBILE", message = "El dispositivo debe ser WEB o MOBILE")
    private String dispositivo = "WEB";

    private boolean forzarCierre = false;

    private String codigoOtp;
}
