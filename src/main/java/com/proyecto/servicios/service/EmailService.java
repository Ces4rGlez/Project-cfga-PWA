package com.proyecto.servicios.service;

public interface EmailService {
    boolean enviarCodigoOtp(String destinatario, String codigoOtp, int vigenciaMinutos);
    boolean enviarCodigoOtpLogin(String destinatario, String codigoOtp, int vigenciaMinutos);
    boolean enviarCodigoVerificacionRegistro(String destinatario, String codigoOtp, int vigenciaMinutos);
    boolean enviarComprobanteTransaccion(String destinatario, boolean exitosa, String nombreProducto,
                                         String monto, String numeroCuenta, String referencia,
                                         String numAutorizacion, String folioTx, String mensaje, String saldoNuevo);
}
