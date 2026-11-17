package com.ecommerce.notificacion.domain.model.gateway;

import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;

public interface SmsGateway {

    ResultadoNotificacion enviarSms(String telefono, String mensaje);
}
