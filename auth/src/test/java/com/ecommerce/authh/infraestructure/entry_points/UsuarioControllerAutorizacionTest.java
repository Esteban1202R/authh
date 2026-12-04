package com.ecommerce.authh.infraestructure.entry_points;

import com.ecommerce.authh.domain.model.Usuario;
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

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// H-01 (idor) y H-02 (saldo): solo el dueno, un admin o el servicio de catalogo
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtService.class, MapperUsuario.class, Permisos.class, LimiteLogin.class})
@TestPropertySource(properties = {
        "seguridad.jwt.secret=secreto-de-prueba-con-mas-de-32-caracteres",
        "seguridad.service-token=token-de-servicio-de-prueba"
})
class UsuarioControllerAutorizacionTest {

    static final String URL = "/api/ecommerce/usuario";
    static final String SERVICIO = "token-de-servicio-de-prueba";

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtService jwtService;

    @MockitoBean
    UsuarioUseCase usuarioUseCase;

    Usuario usuario(Long id, String rol) {
        return new Usuario(id, "Ana", "ana@t.co", "hash", rol, null, 30, BigDecimal.TEN);
    }

    String bearer(Long id, String rol) {
        return "Bearer " + jwtService.generar(usuario(id, rol));
    }

    @Test
    void get_sin_token_401() throws Exception {
        mvc.perform(get(URL + "/7")).andExpect(status().isUnauthorized());
    }

    @Test
    void get_otro_usuario_403() throws Exception {
        mvc.perform(get(URL + "/7").header("Authorization", bearer(8L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void get_propio_200() throws Exception {
        when(usuarioUseCase.buscarPorIdUsuario(7L)).thenReturn(usuario(7L, "USER"));

        mvc.perform(get(URL + "/7").header("Authorization", bearer(7L, "USER")))
                .andExpect(status().isOk());
    }

    @Test
    void get_admin_200() throws Exception {
        when(usuarioUseCase.buscarPorIdUsuario(7L)).thenReturn(usuario(7L, "USER"));

        mvc.perform(get(URL + "/7").header("Authorization", bearer(1L, "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void get_servicio_200() throws Exception {
        when(usuarioUseCase.buscarPorIdUsuario(7L)).thenReturn(usuario(7L, "USER"));

        mvc.perform(get(URL + "/7").header("X-Service-Token", SERVICIO))
                .andExpect(status().isOk());
    }

    @Test
    void service_token_equivocado_401() throws Exception {
        mvc.perform(get(URL + "/7").header("X-Service-Token", "otro"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void delete_otro_usuario_403() throws Exception {
        mvc.perform(delete(URL + "/7").header("Authorization", bearer(8L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void saldo_de_otro_usuario_403() throws Exception {
        mvc.perform(get(URL + "/saldo/7").header("Authorization", bearer(8L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_con_id_ajeno_403() throws Exception {
        mvc.perform(put(URL + "/update").header("Authorization", bearer(8L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":7,\"clave\":\"ClaveDelAtacante1\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_propio_200() throws Exception {
        when(usuarioUseCase.actualizaUsuario(any())).thenReturn(usuario(7L, "USER"));

        mvc.perform(put(URL + "/update").header("Authorization", bearer(7L, "USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":7,\"nombre\":\"Ana\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void recargar_como_user_403() throws Exception {
        mvc.perform(put(URL + "/saldo/recargar/7/1000000").header("Authorization", bearer(7L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void recargar_como_admin_200() throws Exception {
        when(usuarioUseCase.recargarSaldo(eq(7L), any())).thenReturn(usuario(7L, "USER"));

        mvc.perform(put(URL + "/saldo/recargar/7/1000").header("Authorization", bearer(1L, "ADMIN")))
                .andExpect(status().isOk());
    }

    // si la compra falla despues de cobrar, catalogo devuelve el dinero con recargar
    @Test
    void recargar_con_service_token_200_para_reembolso() throws Exception {
        when(usuarioUseCase.recargarSaldo(eq(7L), any())).thenReturn(usuario(7L, "USER"));

        mvc.perform(put(URL + "/saldo/recargar/7/1000").header("X-Service-Token", SERVICIO))
                .andExpect(status().isOk());
    }

    @Test
    void descontar_como_user_403() throws Exception {
        mvc.perform(put(URL + "/saldo/descontar/7/1000").header("Authorization", bearer(8L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void descontar_con_service_token_200() throws Exception {
        when(usuarioUseCase.descontarSaldo(eq(7L), any())).thenReturn(usuario(7L, "USER"));

        mvc.perform(put(URL + "/saldo/descontar/7/1000").header("X-Service-Token", SERVICIO))
                .andExpect(status().isOk());
    }

    @Test
    void save_sin_token_200() throws Exception {
        when(usuarioUseCase.guardarUsuario(any())).thenReturn(usuario(9L, "USER"));

        mvc.perform(post(URL + "/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@t.co\",\"clave\":\"clave1234\",\"edad\":30}"))
                .andExpect(status().isOk());
    }
}
