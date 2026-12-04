package com.ecommerce.authh.infraestructure.security;

import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// maximo 5 intentos de login por minuto por cada ip + correo (contra fuerza bruta)
@Component
public class LimiteLogin {

    private static final int INTENTOS_POR_MINUTO = 5;

    private final Map<String, Bucket> cupos = new ConcurrentHashMap<>();

    public boolean permitir(String clave) {
        return cupos.computeIfAbsent(clave, k -> nuevoCupo()).tryConsume(1);
    }

    private Bucket nuevoCupo() {
        return Bucket.builder()
                .addLimit(limite -> limite.capacity(INTENTOS_POR_MINUTO)
                        .refillIntervally(INTENTOS_POR_MINUTO, Duration.ofMinutes(1)))
                .build();
    }
}
