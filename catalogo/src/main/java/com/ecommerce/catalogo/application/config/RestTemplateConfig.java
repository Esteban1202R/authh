package com.ecommerce.catalogo.application.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class RestTemplateConfig {

    // con tiempos limite: si auth o notificacion no responden la peticion no se queda colgada
    @Bean
    public RestTemplate restTemplate(@Value("${seguridad.service-token:}") String serviceToken) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        RestTemplate restTemplate = new RestTemplate(fabrica);
        restTemplate.getInterceptors().add(new ServiceTokenInterceptor(serviceToken));
        return restTemplate;
    }
}
