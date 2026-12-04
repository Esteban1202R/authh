package com.ecommerce.notificacion.infraestructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// notificacion es interno: solo auth y catalogo, con el token compartido en X-Service-Token
// sin esto cualquiera podia mandar sms y correos con la cuenta de twilio y el correo del sistema
@Component
public class ServiceTokenFiltro extends OncePerRequestFilter {

    private final byte[] tokenEsperado;

    public ServiceTokenFiltro(@Value("${seguridad.service-token:}") String tokenEsperado) {
        this.tokenEsperado = tokenEsperado.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String recibido = peticion.getHeader("X-Service-Token");

        // sin token configurado no entra nadie; la comparacion es de tiempo constante
        boolean valido = recibido != null && tokenEsperado.length > 0
                && MessageDigest.isEqual(tokenEsperado, recibido.getBytes(StandardCharsets.UTF_8));

        if (!valido) {
            respuesta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            respuesta.setContentType("application/json");
            respuesta.getWriter().write("{\"error\":\"Servicio no autorizado\"}");
            return;
        }

        cadena.doFilter(peticion, respuesta);
    }
}
