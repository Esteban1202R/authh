package com.ecommerce.notificacion.domain.model.gateway;

import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;

public interface EmailGateway {

    ResultadoNotificacion enviarEmail(String email, String asunto, String mensaje);
}
