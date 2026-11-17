package com.ecommerce.notificacion.infraestructure.driver_adapters.notificacion_email;

import com.ecommerce.notificacion.domain.model.CanalNotificacion;
import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;
import com.ecommerce.notificacion.domain.model.gateway.EmailGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SmtpEmailGatewayImpl implements EmailGateway {

    private static final String ENVIADA = "ENVIADA";
    private static final String RECHAZADA = "RECHAZADA";

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String remitente;

    @Override
    public ResultadoNotificacion enviarEmail(String email, String asunto, String mensaje) {

        if (remitente.isBlank()) {
            return new ResultadoNotificacion(RECHAZADA, CanalNotificacion.EMAIL, null,
                    "Faltan las credenciales del correo en las variables de entorno");
        }

        try {
            SimpleMailMessage correo = new SimpleMailMessage();
            correo.setFrom(remitente);
            correo.setTo(email);
            correo.setSubject(asunto);
            correo.setText(mensaje);
            mailSender.send(correo);

            return new ResultadoNotificacion(ENVIADA, CanalNotificacion.EMAIL, null,
                    "El servidor de correo acepto el mensaje");
        } catch (MailException error) {
            return new ResultadoNotificacion(RECHAZADA, CanalNotificacion.EMAIL, null,
                    "No se pudo enviar el correo: " + error.getMessage());
        }
    }
}
