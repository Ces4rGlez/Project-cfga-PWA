package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.service.EmailService;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.sender:${spring.mail.username:}}")
    private String remitente;

    @Override
    public boolean enviarCodigoOtp(String destinatario, String codigoOtp, int vigenciaMinutos) {
        if (mailSender == null || remitente == null || remitente.isBlank()) {
            log.info("SMTP no configurado en entorno. OTP transaccion simulado para {}: [{}]", destinatario, codigoOtp);
            return false;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(remitente);
            helper.setTo(destinatario);
            helper.setSubject("Autorización de Transacción - Código de Seguridad 2FA");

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

            helper.setText(html, true);
            mailSender.send(message);
            log.info("Código OTP 2FA de transacción enviado exitosamente por correo a {}", destinatario);
            return true;
        } catch (Exception e) {
            log.warn("Error enviando correo SMTP a {}: {}. OTP permanece accesible en log/demo: [{}]",
                    destinatario, e.getMessage(), codigoOtp);
            return false;
        }
    }

    @Override
    public boolean enviarCodigoOtpLogin(String destinatario, String codigoOtp, int vigenciaMinutos) {
        if (mailSender == null || remitente == null || remitente.isBlank()) {
            log.info("SMTP no configurado en entorno. OTP login simulado para {}: [{}]", destinatario, codigoOtp);
            return false;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(remitente);
            helper.setTo(destinatario);
            helper.setSubject("Inicio de Sesión: Código de Seguridad 2FA - GestoPago");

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

            helper.setText(html, true);
            mailSender.send(message);
            log.info("Código OTP 2FA de login enviado exitosamente por correo a {}", destinatario);
            return true;
        } catch (Exception e) {
            log.warn("Error enviando correo SMTP de login a {}: {}. OTP permanece accesible en log/demo: [{}]",
                    destinatario, e.getMessage(), codigoOtp);
            return false;
        }
    }
}
