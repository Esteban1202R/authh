package com.ecommerce.authh.infraestructure.entry_points;

import com.ecommerce.authh.domain.exception.ValidacionNegocioException;
import com.ecommerce.authh.domain.model.Usuario;
import com.ecommerce.authh.domain.usecase.UsuarioUseCase;
import com.ecommerce.authh.infraestructure.mapper.MapperUsuario;
import com.ecommerce.authh.infraestructure.security.JwtService;
import com.ecommerce.authh.infraestructure.security.LimiteLogin;
import com.ecommerce.authh.infraestructure.security.Permisos;
import com.ecommerce.authh.infraestructure.security.SecurityConfig;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// pruebas de los hallazgos de seguridad: cada una reproduce el ataque y espera que ahora falle
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtService.class, MapperUsuario.class, Permisos.class, LimiteLogin.class})
@TestPropertySource(properties = {
        "seguridad.jwt.secret=" + UsuarioControllerSecurityTest.SECRETO,
        "seguridad.jwt.minutos=60",
        "seguridad.service-token=token-de-servicio-de-prueba"
})
class UsuarioControllerSecurityTest {

    static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres";
    static final String URL = "/api/ecommerce/usuario";

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    UsuarioUseCase usuarioUseCase;

    Usuario usuario(Long id, String rol) {
        return new Usuario(id, "Ana", "ana@t.co", "hash", rol, null, 30, BigDecimal.ZERO);
    }

    // arma un token a mano para probar vencimiento y firmas ajenas
    String tokenFirmadoCon(String secreto, Instant vence) {
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("7").claim("rol", "USER")
                .issuedAt(vence.minusSeconds(3600)).expiresAt(vence).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    @Test
    void login_valido_devuelve_token() throws Exception {
        when(usuarioUseCase.loginUsuario("ana@t.co", "clave1234")).thenReturn(usuario(7L, "USER"));

        mvc.perform(post(URL + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"ana@t.co\",\"clave\":\"clave1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(3600));
    }

    @Test
    void login_invalido_devuelve_401() throws Exception {
        when(usuarioUseCase.loginUsuario("ana@t.co", "mala"))
                .thenThrow(new ValidacionNegocioException("Credenciales incorrectas"));

        mvc.perform(post(URL + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"ana@t.co\",\"clave\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Credenciales incorrectas")));
    }

    @Test
    void token_emitido_por_login_es_aceptado() throws Exception {
        when(usuarioUseCase.buscarPorIdUsuario(7L)).thenReturn(usuario(7L, "USER"));

        mvc.perform(get(URL + "/7").header("Authorization", "Bearer " + jwtService.generar(usuario(7L, "USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void token_vencido_da_401() throws Exception {
        String vencido = tokenFirmadoCon(SECRETO, Instant.now().minusSeconds(120));

        mvc.perform(get(URL + "/7").header("Authorization", "Bearer " + vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void token_con_firma_alterada_da_401() throws Exception {
        String ajeno = tokenFirmadoCon("otro-secreto-distinto-de-mas-de-32-caracteres", Instant.now().plusSeconds(600));

        mvc.perform(get(URL + "/7").header("Authorization", "Bearer " + ajeno))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void token_basura_da_401() throws Exception {
        mvc.perform(get(URL + "/7").header("Authorization", "Bearer esto.no.es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }
}
