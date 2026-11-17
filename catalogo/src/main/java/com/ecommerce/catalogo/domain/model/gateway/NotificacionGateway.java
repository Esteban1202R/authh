package com.ecommerce.catalogo.domain.model.gateway;

// le pide al microservicio de notificacion que avise al usuario por SMS y por correo
public interface NotificacionGateway {

    void notificar(String tipo, String telefono, String email, String mensaje);
}
