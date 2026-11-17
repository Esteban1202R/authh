package com.ecommerce.catalogo.infraestructure.driver_adapters.external_repository;

import com.ecommerce.catalogo.domain.model.gateway.NotificacionGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

// llama a la api del microservicio de notificacion
@Component
@RequiredArgsConstructor
public class NotificacionGatewayImpl implements NotificacionGateway {

    private final RestTemplate restTemplate;

    @Value("${notificacion.url}")
    private String notificacionUrl;

    // manda por cada canal que tenga dato: SMS si hay celular, EMAIL si hay correo
    @Override
    public void notificar(String tipo, String telefono, String email, String mensaje) {
        if (telefono != null && !telefono.isBlank()) {
            enviar(tipo, Map.of("tipo", tipo, "telefono", telefono, "mensaje", mensaje, "canal", "SMS"));
        }

        if (email != null && !email.isBlank()) {
            enviar(tipo, Map.of("tipo", tipo, "email", email, "mensaje", mensaje, "canal", "EMAIL"));
        }
    }

    private void enviar(String tipo, Map<String, String> peticion) {
        try {
            String respuesta = restTemplate.postForObject(notificacionUrl + "/enviar", peticion, String.class);
            System.out.println("Notificacion " + tipo + " " + peticion.get("canal") + ": " + respuesta);
        } catch (Exception error) {
            // la compra ya quedo hecha, si notificacion falla no se revierte
            System.out.println("No se pudo notificar " + tipo + " " + peticion.get("canal") + ": " + error.getMessage());
        }
    }
}
