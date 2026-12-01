package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    private final RestTemplate restTemplate;

    @Value("${brevo.api.key:}")
    private String brevoApiKey;

    @Value("${spring.mail.sender:}")
    private String remitente;

    public EmailServiceImpl(RestTemplate brevoRestTemplate) {
        this.restTemplate = brevoRestTemplate;
    }

    @Override
    public boolean enviarCodigoOtp(String destinatario, String codigoOtp, int vigenciaMinutos) {
        String html = "<div style='font-family: Arial, sans-serif; max-width: 500px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 12px; background-color: #ffffff;'>"
                + "<div style='text-align: center; margin-bottom: 20px;'>"
                + "<h2 style='color: #0284c7; margin: 0; font-size: 22px;'>GestoPago Digital</h2>"
                + "<span style='font-size: 11px; font-weight: bold; color: #0284c7; background-color: #e0f2fe; padding: 3px 8px; border-radius: 12px; text-transform: uppercase;'>Autorización Financiera</span>"
                + "</div>"
                + "<p style='color: #334155; font-size: 14px; line-height: 1.5;'>Has solicitado autorizar una <strong>operación financiera (recarga o pago de servicio)</strong> desde tu cuenta bancaria digital.</p>"
                + "<p style='color: #334155; font-size: 14px;'>Para confirmar y debitar el importe correspondiente, introduce este código de seguridad:</p>"
                + "<div style='background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%); border: 2px dashed #0284c7; border-radius: 10px; padding: 18px; text-align: center; margin: 22px 0;'>"
                + "<span style='font-size: 34px; font-weight: 800; letter-spacing: 8px; color: #0369a1; font-family: monospace;'>" + codigoOtp + "</span>"
                + "</div>"
                + "<p style='color: #64748b; font-size: 12px; margin-bottom: 6px;'>• Válido por <strong>" + vigenciaMinutos + " minutos</strong>.</p>"
                + "<p style='color: #64748b; font-size: 12px; margin-top: 0;'>• Si tú no iniciaste esta transacción, comunícate inmediatamente con soporte.</p>"
                + "<hr style='border: 0; border-top: 1px solid #e2e8f0; margin: 24px 0;' />"
                + "<p style='color: #94a3b8; font-size: 11px; text-align: center; margin: 0;'>Ecosistema de Comercio Digital GestoPago &copy; 2026</p>"
                + "</div>";

        return enviarViaBrevoApi(destinatario, "Autorización de Transacción - Código de Seguridad 2FA", html, codigoOtp, "transaccion");
    }

    @Override
    public boolean enviarCodigoOtpLogin(String destinatario, String codigoOtp, int vigenciaMinutos) {
        String html = "<div style='font-family: Arial, sans-serif; max-width: 500px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 12px; background-color: #ffffff;'>"
                + "<div style='text-align: center; margin-bottom: 20px;'>"
                + "<h2 style='color: #0284c7; margin: 0; font-size: 22px;'>GestoPago Digital</h2>"
                + "<span style='font-size: 11px; font-weight: bold; color: #16a34a; background-color: #dcfce7; padding: 3px 8px; border-radius: 12px; text-transform: uppercase;'>Acceso a Cuenta</span>"
                + "</div>"
                + "<p style='color: #334155; font-size: 14px; line-height: 1.5;'>Detectamos un <strong>intento de inicio de sesión</strong> con tus credenciales en la plataforma GestoPago Digital.</p>"
                + "<p style='color: #334155; font-size: 14px;'>Para confirmar tu identidad y habilitar el acceso a tu cuenta bancaria y catálogo de servicios, ingresa el siguiente código de 6 dígitos:</p>"
                + "<div style='background: linear-gradient(135deg, #f0fdf4 0%, #ecfdf5 100%); border: 2px dashed #16a34a; border-radius: 10px; padding: 18px; text-align: center; margin: 22px 0;'>"
                + "<span style='font-size: 34px; font-weight: 800; letter-spacing: 8px; color: #15803d; font-family: monospace;'>" + codigoOtp + "</span>"
                + "</div>"
                + "<p style='color: #64748b; font-size: 12px; margin-bottom: 6px;'>• Este código temporal expira en <strong>" + vigenciaMinutos + " minutos</strong>.</p>"
                + "<p style='color: #b91c1c; font-size: 12px; margin-top: 0;'>• Si tú no intentaste ingresar, te recomendamos cambiar tu contraseña de inmediato.</p>"
                + "<hr style='border: 0; border-top: 1px solid #e2e8f0; margin: 24px 0;' />"
                + "<p style='color: #94a3b8; font-size: 11px; text-align: center; margin: 0;'>Ecosistema de Comercio Digital GestoPago &copy; 2026</p>"
                + "</div>";

        return enviarViaBrevoApi(destinatario, "Inicio de Sesión: Código de Seguridad 2FA - GestoPago", html, codigoOtp, "login");
    }

    @Override
    public boolean enviarCodigoVerificacionRegistro(String destinatario, String codigoOtp, int vigenciaMinutos) {
        String html = "<div style='font-family: Arial, sans-serif; max-width: 500px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 12px; background-color: #ffffff;'>"
                + "<div style='text-align: center; margin-bottom: 20px;'>"
                + "<h2 style='color: #0284c7; margin: 0; font-size: 22px;'>GestoPago Digital</h2>"
                + "<span style='font-size: 11px; font-weight: bold; color: #0284c7; background-color: #e0f2fe; padding: 3px 8px; border-radius: 12px; text-transform: uppercase;'>Verificación de Correo</span>"
                + "</div>"
                + "<p style='color: #334155; font-size: 14px; line-height: 1.5;'>¡Gracias por registrarte en <strong>GestoPago Digital</strong>! Para confirmar que tu correo electrónico es correcto y continuar con la apertura de tu cuenta, ingresa el siguiente código:</p>"
                + "<div style='background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%); border: 2px dashed #0284c7; border-radius: 10px; padding: 18px; text-align: center; margin: 22px 0;'>"
                + "<span style='font-size: 34px; font-weight: 800; letter-spacing: 8px; color: #0369a1; font-family: monospace;'>" + codigoOtp + "</span>"
                + "</div>"
                + "<p style='color: #64748b; font-size: 12px; margin-bottom: 6px;'>• Válido por <strong>" + vigenciaMinutos + " minutos</strong>.</p>"
                + "<p style='color: #64748b; font-size: 12px; margin-top: 0;'>• Si no solicitaste este registro, puedes ignorar este mensaje.</p>"
                + "<hr style='border: 0; border-top: 1px solid #e2e8f0; margin: 24px 0;' />"
                + "<p style='color: #94a3b8; font-size: 11px; text-align: center; margin: 0;'>Ecosistema de Comercio Digital GestoPago &copy; 2026</p>"
                + "</div>";

        return enviarViaBrevoApi(destinatario, "Verifica tu correo electrónico - GestoPago Digital", html, codigoOtp, "registro");
    }

    @Override
    public boolean enviarComprobanteTransaccion(String destinatario, boolean exitosa, String nombreCliente,
                                                String tipoOperacion, String nombreProducto,
                                                String monto, String comision, String upc,
                                                String numeroCuenta, String referencia,
                                                String numAutorizacion, String folioTx,
                                                String mensaje, String legend, String saldoNuevo,
                                                String fechaOperacion) {
        if (destinatario == null || destinatario.trim().isEmpty()) {
            return false;
        }
        String estadoTexto = exitosa ? "OPERACIÓN EXITOSA" : "OPERACIÓN RECHAZADA";
        String colorEstado = exitosa ? "#16a34a" : "#dc2626";
        String bgEstado = exitosa ? "#dcfce7" : "#fee2e2";
        String titulo = exitosa ? "Comprobante de Operación Exitosa" : "Aviso de Operación No Procesada";
        String cuentaEnmascarada = (numeroCuenta != null && numeroCuenta.length() >= 4)
                ? "****" + numeroCuenta.substring(numeroCuenta.length() - 4)
                : safeText(numeroCuenta);
        String comisionTexto = (comision != null && !comision.isBlank()) ? "$" + comision.trim() + " MXN" : "$0.00 MXN";
        String saludo = (nombreCliente != null && !nombreCliente.isBlank()) ? "Hola " + nombreCliente.trim() + "," : "Estimado cliente,";
        String legendHtml = (legend != null && !legend.isBlank())
                ? "<p style='color: #334155; font-size: 12px; background-color: #e0f2fe; border-left: 3px solid #0284c7; padding: 10px 12px; border-radius: 6px; margin: 0 0 12px 0;'><strong>Información del proveedor:</strong> " + legend.trim() + "</p>"
                : "";

        String html = "<div style='font-family: Arial, sans-serif; max-width: 520px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 12px; background-color: #ffffff;'>"
                + "<div style='text-align: center; margin-bottom: 16px;'>"
                + "<h2 style='color: #0284c7; margin: 0; font-size: 22px;'>GestoPago Digital</h2>"
                + "<p style='color: #64748b; font-size: 12px; margin: 4px 0 12px 0;'>Comprobante electrónico de operación</p>"
                + "</div>"
                + "<p style='color: #0f172a; font-size: 14px; font-weight: bold; margin: 0 0 10px 0;'>" + saludo + "</p>"
                + "<div style='margin-bottom: 16px;'>"
                + "<span style='font-size: 11px; font-weight: bold; color: " + colorEstado + "; background-color: " + bgEstado + "; border: 1px solid " + colorEstado + "; padding: 4px 12px; border-radius: 14px; text-transform: uppercase;'>" + estadoTexto + "</span>"
                + "</div>"
                + "<div style='background-color: #f8fafc; border: 1px solid #e2e8f0; border-radius: 10px; padding: 16px; margin-bottom: 16px;'>"
                + "<table style='width: 100%; border-collapse: collapse; font-size: 13px; color: #334155;'>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Tipo de operación:</td><td style='padding: 6px 0; text-align: right; font-weight: bold; border-bottom: 1px solid #e2e8f0;'>" + safeText(tipoOperacion) + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Producto / Servicio:</td><td style='padding: 6px 0; text-align: right; font-weight: bold; border-bottom: 1px solid #e2e8f0;'>" + safeText(nombreProducto) + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Importe:</td><td style='padding: 6px 0; text-align: right; font-weight: bold; font-size: 15px; color: #0f172a; border-bottom: 1px solid #e2e8f0;'>$" + safeText(monto) + " MXN</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Comisión:</td><td style='padding: 6px 0; text-align: right; border-bottom: 1px solid #e2e8f0;'>" + comisionTexto + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Folio UPC:</td><td style='padding: 6px 0; text-align: right; font-family: monospace; border-bottom: 1px solid #e2e8f0;'>" + safeText(upc) + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>ID de transacción:</td><td style='padding: 6px 0; text-align: right; font-family: monospace; border-bottom: 1px solid #e2e8f0;'>" + safeText(folioTx) + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Autorización:</td><td style='padding: 6px 0; text-align: right; font-family: monospace; border-bottom: 1px solid #e2e8f0;'>" + safeText(numAutorizacion) + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Teléfono / Referencia:</td><td style='padding: 6px 0; text-align: right; font-family: monospace; border-bottom: 1px solid #e2e8f0;'>" + safeText(referencia) + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Cuenta de cargo:</td><td style='padding: 6px 0; text-align: right; font-family: monospace; border-bottom: 1px solid #e2e8f0;'>" + cuentaEnmascarada + "</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b; border-bottom: 1px solid #e2e8f0;'>Saldo disponible:</td><td style='padding: 6px 0; text-align: right; font-weight: bold; border-bottom: 1px solid #e2e8f0;'>$" + safeText(saldoNuevo) + " MXN</td></tr>"
                + "<tr><td style='padding: 6px 0; color: #64748b;'>Fecha de operación:</td><td style='padding: 6px 0; text-align: right;'>" + safeText(fechaOperacion) + "</td></tr>"
                + "</table>"
                + "</div>"
                + legendHtml
                + "<p style='color: #475569; font-size: 12px; background-color: #f1f5f9; padding: 10px 12px; border-radius: 8px; margin: 0 0 16px 0;'><strong>Detalle:</strong> " + safeText(mensaje) + "</p>"
                + "<hr style='border: 0; border-top: 1px solid #e2e8f0; margin: 20px 0;' />"
                + "<p style='color: #94a3b8; font-size: 11px; text-align: center; margin: 0;'>Conserva este comprobante para cualquier aclaración sobre tu operación.<br/>Ecosistema de Comercio Digital GestoPago &copy; 2026</p>"
                + "</div>";

        return enviarViaBrevoApi(destinatario, titulo + " - GestoPago Digital", html, folioTx, "comprobante");
    }

    private String safeText(String val) {
        return val != null && !val.trim().isEmpty() ? val.trim() : "N/A";
    }

    private boolean enviarViaBrevoApi(String destinatario, String asunto, String htmlContent, String codigoOtp, String tipo) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("api-key", brevoApiKey);

            Map<String, Object> body = Map.of(
                    "sender", Map.of("name", "GestoPago Digital", "email", remitente),
                    "to", List.of(Map.of("email", destinatario)),
                    "subject", asunto,
                    "htmlContent", htmlContent
            );

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(BREVO_API_URL, request, String.class);
            log.info("Código OTP 2FA de {} enviado exitosamente por Brevo API a {}", tipo, destinatario);
            return true;
        } catch (Exception e) {
            log.warn("Error enviando correo Brevo API de {} a {}: {}. OTP permanece accesible en log/demo: [{}]",
                    tipo, destinatario, e.getMessage(), codigoOtp);
            return false;
        }
    }
}
