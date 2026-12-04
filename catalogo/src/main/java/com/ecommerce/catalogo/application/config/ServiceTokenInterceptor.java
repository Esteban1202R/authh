package com.ecommerce.catalogo.application.config;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

// cada llamada a auth o notificacion lleva el token compartido entre microservicios
public class ServiceTokenInterceptor implements ClientHttpRequestInterceptor {

    private final String serviceToken;

    public ServiceTokenInterceptor(String serviceToken) {
        this.serviceToken = serviceToken;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest peticion, byte[] cuerpo, ClientHttpRequestExecution ejecucion)
            throws IOException {
        peticion.getHeaders().set("X-Service-Token", serviceToken);
        return ejecucion.execute(peticion, cuerpo);
    }
}
