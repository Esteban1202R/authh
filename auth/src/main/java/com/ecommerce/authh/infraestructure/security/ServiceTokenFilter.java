package com.ecommerce.authh.infraestructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

// los otros microservicios se identifican con X-Service-Token y quedan con ROLE_SERVICE
public class ServiceTokenFilter extends OncePerRequestFilter {

    public static final String ENCABEZADO = "X-Service-Token";

    private final byte[] tokenEsperado;

    public ServiceTokenFilter(String tokenEsperado) {
        this.tokenEsperado = tokenEsperado == null ? new byte[0] : tokenEsperado.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String recibido = peticion.getHeader(ENCABEZADO);

        // sin token configurado nadie entra como servicio; la comparacion es de tiempo constante
        if (recibido != null && tokenEsperado.length > 0
                && MessageDigest.isEqual(tokenEsperado, recibido.getBytes(StandardCharsets.UTF_8))) {
            UsernamePasswordAuthenticationToken servicio = UsernamePasswordAuthenticationToken.authenticated(
                    "servicio", null, List.of(new SimpleGrantedAuthority("ROLE_SERVICE")));
            SecurityContextHolder.getContext().setAuthentication(servicio);
        }

        cadena.doFilter(peticion, respuesta);
    }
}
