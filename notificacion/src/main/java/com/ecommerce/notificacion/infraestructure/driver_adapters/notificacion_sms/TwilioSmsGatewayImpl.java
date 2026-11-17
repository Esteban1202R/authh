package com.ecommerce.notificacion.infraestructure.driver_adapters.notificacion_sms;

import com.ecommerce.notificacion.domain.model.CanalNotificacion;
import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;
import com.ecommerce.notificacion.domain.model.gateway.SmsGateway;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class TwilioSmsGatewayImpl implements SmsGateway {

    private static final String ACEPTADA = "ACEPTADA_POR_PROVEEDOR";
    private static final String RECHAZADA = "RECHAZADA";

    private final TwilioClient twilioClient;

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.numero-origen}")
    private String numeroOrigen;

    @Override
    public ResultadoNotificacion enviarSms(String telefono, String mensaje) {

        if (accountSid.isBlank() || numeroOrigen.isBlank()) {
            return new ResultadoNotificacion(RECHAZADA, CanalNotificacion.SMS, null,
                    "Faltan las credenciales de Twilio en las variables de entorno");
        }

        try {
            TwilioResponse respuesta = twilioClient.enviarMensaje(accountSid,
                    Map.of("To", telefono, "From", numeroOrigen, "Body", mensaje));

            return new ResultadoNotificacion(ACEPTADA, CanalNotificacion.SMS,
                    respuesta.getSid(), "Twilio acepto el mensaje, estado: " + respuesta.getStatus());
        } catch (FeignException.Unauthorized error) {
            return new ResultadoNotificacion(RECHAZADA, CanalNotificacion.SMS, null,
                    "Twilio rechazo las credenciales (401), revise el account sid y el auth token");
        } catch (FeignException error) {
            // twilio responde 4xx con el motivo en el cuerpo
            return new ResultadoNotificacion(RECHAZADA, CanalNotificacion.SMS, null,
                    "Twilio rechazo el mensaje (" + error.status() + "): " + error.contentUTF8());
        }
    }
}
