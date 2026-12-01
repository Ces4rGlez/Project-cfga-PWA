package com.proyecto.servicios.service;

import com.proyecto.servicios.model.request.gestopago.OtpRequestDTO;
import com.proyecto.servicios.model.response.gestopago.OtpResponseDTO;

public interface TwoFactorOtpService {

    OtpResponseDTO generarOtp(OtpRequestDTO request);

    boolean validarOtp(String numeroCuenta, String otp);

    void consumirOtp(String numeroCuenta);

    OtpResponseDTO generarOtpLogin(String correoElectronico);

    boolean validarOtpLogin(String correoElectronico, String otp);

    void consumirOtpLogin(String correoElectronico);

    String obtenerSecretTotp(String correoElectronico);

    boolean validarTotp(String correoElectronico, String codigo);

    String generarUriTotp(String correoElectronico);

    OtpResponseDTO generarOtpRegistro(String correoElectronico);

    boolean validarOtpRegistro(String correoElectronico, String codigo);
}
