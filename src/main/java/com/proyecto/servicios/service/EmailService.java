package com.proyecto.servicios.service;

public interface EmailService {
    boolean enviarCodigoOtp(String destinatario, String codigoOtp, int vigenciaMinutos);
    boolean enviarCodigoOtpLogin(String destinatario, String codigoOtp, int vigenciaMinutos);
}
