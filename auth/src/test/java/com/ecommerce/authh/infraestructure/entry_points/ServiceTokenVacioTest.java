package com.ecommerce.authh.infraestructure.entry_points;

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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// si SERVICE_TOKEN no esta configurado, un encabezado vacio no puede pasar como servicio
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtService.class, MapperUsuario.class, Permisos.class, LimiteLogin.class})
@TestPropertySource(properties = {
        "seguridad.jwt.secret=secreto-de-prueba-con-mas-de-32-caracteres",
        "seguridad.service-token="
})
class ServiceTokenVacioTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UsuarioUseCase usuarioUseCase;

    @Test
    void service_token_vacio_no_autentica() throws Exception {
        mvc.perform(put("/api/ecommerce/usuario/saldo/descontar/7/1000").header("X-Service-Token", ""))
                .andExpect(status().isUnauthorized());
    }
}
