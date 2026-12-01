package com.proyecto.servicios.service;

public interface EmailService {
    boolean enviarCodigoOtp(String destinatario, String codigoOtp, int vigenciaMinutos);
    boolean enviarCodigoOtpLogin(String destinatario, String codigoOtp, int vigenciaMinutos);
    boolean enviarCodigoVerificacionRegistro(String destinatario, String codigoOtp, int vigenciaMinutos);
    boolean enviarComprobanteTransaccion(String destinatario, boolean exitosa, String nombreCliente,
                                         String tipoOperacion, String nombreProducto,
                                         String monto, String comision, String upc,
                                         String numeroCuenta, String referencia,
                                         String numAutorizacion, String folioTx,
                                         String mensaje, String legend, String saldoNuevo,
                                         String fechaOperacion);
}
