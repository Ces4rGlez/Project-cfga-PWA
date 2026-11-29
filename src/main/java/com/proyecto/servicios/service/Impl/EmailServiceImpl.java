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
