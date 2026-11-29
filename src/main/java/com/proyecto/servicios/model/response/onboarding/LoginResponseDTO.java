package com.proyecto.servicios.model.response.onboarding;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponseDTO {
    private String token;
    private String correoElectronico;
    private Long idUsuario;
    private Long idCliente;
    private String numeroCuenta;
    private BigDecimal saldo;
    private Boolean activo;
    private String rol;
    private String mensaje;
    private String dispositivo;

    @JsonProperty("requiere2FA")
    private Boolean requiere2FA;

    @JsonProperty("destinatarioEnmascarado")
    private String destinatarioEnmascarado;

    @JsonProperty("codigoOtpDemo")
    private String codigoOtpDemo;

    @JsonProperty("requiere2fa")
    public Boolean getRequiere2faLower() {
        return requiere2FA;
    }
}
