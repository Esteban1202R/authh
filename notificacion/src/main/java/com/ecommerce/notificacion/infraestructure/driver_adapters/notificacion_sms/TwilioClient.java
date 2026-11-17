package com.ecommerce.notificacion.infraestructure.driver_adapters.notificacion_sms;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

// cliente feign de la api de mensajes de twilio
@FeignClient(name = "twilio", url = "${twilio.url}", configuration = TwilioFeignConfig.class)
public interface TwilioClient {

    // twilio recibe los datos como formulario (To, From, Body), no como json
    @PostMapping(value = "/2010-04-01/Accounts/{accountSid}/Messages.json",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    TwilioResponse enviarMensaje(@PathVariable("accountSid") String accountSid,
                                 @RequestBody Map<String, ?> formulario);
}
