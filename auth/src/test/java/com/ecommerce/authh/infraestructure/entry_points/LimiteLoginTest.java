package com.ecommerce.authh.infraestructure.entry_points;

import com.ecommerce.authh.domain.exception.ValidacionNegocioException;
import com.ecommerce.authh.domain.usecase.UsuarioUseCase;
import com.ecommerce.authh.infraestructure.mapper.MapperUsuario;
import com.ecommerce.authh.infraestructure.security.JwtService;
import com.ecommerce.authh.infraestructure.security.LimiteLogin;
import com.ecommerce.authh.infraestructure.security.Permisos;
import com.ecommerce.authh.infraestructure.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// H-07: fuerza bruta en el login
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtService.class, MapperUsuario.class, Permisos.class, LimiteLogin.class})
@TestPropertySource(properties = "seguridad.jwt.secret=secreto-de-prueba-con-mas-de-32-caracteres")
class LimiteLoginTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UsuarioUseCase usuarioUseCase;

    @Test
    void sexto_intento_en_un_minuto_da_429() throws Exception {
        when(usuarioUseCase.loginUsuario(anyString(), anyString()))
                .thenThrow(new ValidacionNegocioException("Credenciales incorrectas"));

        for (int intento = 1; intento <= 5; intento++) {
            mvc.perform(post("/api/ecommerce/usuario/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correo\":\"victima@t.co\",\"clave\":\"intento" + intento + "\"}"))
                    .andExpect(status().isUnauthorized());
        }

        mvc.perform(post("/api/ecommerce/usuario/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"VICTIMA@t.co\",\"clave\":\"intento6\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void otro_correo_tiene_su_propio_cupo() throws Exception {
        when(usuarioUseCase.loginUsuario(anyString(), anyString()))
                .thenThrow(new ValidacionNegocioException("Credenciales incorrectas"));

        for (int intento = 1; intento <= 5; intento++) {
            mvc.perform(post("/api/ecommerce/usuario/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"correo\":\"uno@t.co\",\"clave\":\"x\"}"));
        }

        mvc.perform(post("/api/ecommerce/usuario/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"dos@t.co\",\"clave\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }
}
