package com.ecommerce.authh.infraestructure.security;

import com.ecommerce.authh.domain.model.Usuario;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

// firma los jwt del login: sub = id del usuario, rol y vencimiento
@Component
public class JwtService {

    private final SecretKey clave;
    private final long segundosDeVida;
    private final NimbusJwtEncoder encoder;

    public JwtService(@Value("${seguridad.jwt.secret}") String secreto,
                      @Value("${seguridad.jwt.minutos:60}") long minutos) {
        // hs256 necesita al menos 256 bits; sin secreto el servicio no debe arrancar
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
        }
        this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.segundosDeVida = minutos * 60;
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
    }

    public String generar(Usuario usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim("rol", usuario.getRol())
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(segundosDeVida))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    public long getSegundosDeVida() {
        return segundosDeVida;
    }

    public SecretKey getClave() {
        return clave;
    }
}
