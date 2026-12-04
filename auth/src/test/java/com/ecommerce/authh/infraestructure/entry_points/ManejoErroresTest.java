package com.ecommerce.authh.infraestructure.entry_points;

import com.ecommerce.authh.domain.exception.NoEncontradoException;
import com.ecommerce.authh.domain.exception.ValidacionNegocioException;
import com.ecommerce.authh.domain.model.Usuario;
import com.ecommerce.authh.domain.usecase.UsuarioUseCase;
import com.ecommerce.authh.infraestructure.mapper.MapperUsuario;
import com.ecommerce.authh.infraestructure.security.JwtService;
import com.ecommerce.authh.infraestructure.security.LimiteLogin;
import com.ecommerce.authh.infraestructure.security.Permisos;
import com.ecommerce.authh.infraestructure.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// H-09 y H-11: codigos http correctos y el rol no entra por el json
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtService.class, MapperUsuario.class, Permisos.class, LimiteLogin.class})
@TestPropertySource(properties = "seguridad.jwt.secret=secreto-de-prueba-con-mas-de-32-caracteres")
class ManejoErroresTest {

    static final String URL = "/api/ecommerce/usuario";

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    UsuarioUseCase usuarioUseCase;

    String admin() {
        return "Bearer " + jwtService.generar(new Usuario(1L, "Admin", "a@t.co", "h", "ADMIN", null, 30, BigDecimal.ZERO));
    }

    @Test
    void save_correo_duplicado_409() throws Exception {
        when(usuarioUseCase.guardarUsuario(any())).thenThrow(new ValidacionNegocioException("El correo ya esta registrado"));

        mvc.perform(post(URL + "/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@t.co\",\"clave\":\"clave1234\",\"edad\":30}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("El correo ya esta registrado"));
    }

    @Test
    void save_menor_de_edad_400() throws Exception {
        when(usuarioUseCase.guardarUsuario(any())).thenThrow(new ValidacionNegocioException("Menor de edad"));

        mvc.perform(post(URL + "/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@t.co\",\"clave\":\"clave1234\",\"edad\":15}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Menor de edad"));
    }

    @Test
    void delete_inexistente_404() throws Exception {
        doThrow(new NoEncontradoException("El usuario no existe")).when(usuarioUseCase).eliminarPorIdUsuario(99L);

        mvc.perform(delete(URL + "/99").header("Authorization", admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("El usuario no existe"));
    }

    @Test
    void recargar_monto_negativo_400() throws Exception {
        when(usuarioUseCase.recargarSaldo(eq(7L), any()))
                .thenThrow(new ValidacionNegocioException("El monto debe ser mayor que cero"));

        mvc.perform(put(URL + "/saldo/recargar/7/-5").header("Authorization", admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El monto debe ser mayor que cero"));
    }

    @Test
    void rol_enviado_en_el_json_no_llega_al_dominio() throws Exception {
        when(usuarioUseCase.guardarUsuario(any())).thenReturn(new Usuario(9L, "Ana", "ana@t.co", "h", "USER", null, 30, BigDecimal.ZERO));

        mvc.perform(post(URL + "/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@t.co\",\"clave\":\"clave1234\",\"edad\":30,\"rol\":\"ADMIN\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<Usuario> enviado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioUseCase).guardarUsuario(enviado.capture());
        assertThat(enviado.getValue().getRol()).isNull();
    }
}
