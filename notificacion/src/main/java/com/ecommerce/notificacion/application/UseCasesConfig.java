package com.ecommerce.notificacion.application;

import com.ecommerce.notificacion.domain.model.gateway.EmailGateway;
import com.ecommerce.notificacion.domain.model.gateway.SmsGateway;
import com.ecommerce.notificacion.domain.usecase.NotificacionUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCasesConfig {

    @Bean
    public NotificacionUseCase notificacionUseCase(SmsGateway smsGateway, EmailGateway emailGateway) {
        return new NotificacionUseCase(smsGateway, emailGateway);
    }
}
