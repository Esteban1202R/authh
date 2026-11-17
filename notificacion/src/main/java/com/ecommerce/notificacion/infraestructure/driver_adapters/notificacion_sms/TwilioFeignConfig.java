package com.ecommerce.notificacion.infraestructure.driver_adapters.notificacion_sms;

import feign.auth.BasicAuthRequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

// sin @Configuration para que solo aplique al cliente de twilio
public class TwilioFeignConfig {

    // twilio se autentica con basic auth: account sid y auth token
    @Bean
    public BasicAuthRequestInterceptor twilioAuth(@Value("${twilio.account-sid}") String accountSid,
                                                  @Value("${twilio.auth-token}") String authToken) {
        return new BasicAuthRequestInterceptor(accountSid, authToken);
    }
}
