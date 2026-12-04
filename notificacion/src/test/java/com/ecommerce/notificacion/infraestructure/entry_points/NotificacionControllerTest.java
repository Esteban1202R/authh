package com.ecommerce.notificacion.infraestructure.entry_points;

import com.ecommerce.notificacion.domain.model.CanalNotificacion;
import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;
import com.ecommerce.notificacion.domain.usecase.NotificacionUseCase;
import com.ecommerce.notificacion.infraestructure.mapper.MapperNotificacion;
import com.ecommerce.notificacion.infraestructure.security.ServiceTokenFiltro;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// H-05: notificacion solo atiende a los otros microservicios
@WebMvcTest(NotificacionController.class)
@Import({MapperNotificacion.class, ServiceTokenFiltro.class})
@TestPropertySource(properties = "seguridad.service-token=token-de-servicio-de-prueba")
class NotificacionControllerTest {

    static final String URL = "/api/ecommerce/notificacion/enviar";
    static final String CUERPO = "{\"tipo\":\"prueba\",\"email\":\"a@t.co\",\"mensaje\":\"hola\",\"canal\":\"EMAIL\"}";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    NotificacionUseCase notificacionUseCase;

    @Test
    void enviar_sin_token_401() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(notificacionUseCase);
    }

    @Test
    void enviar_token_invalido_401() throws Exception {
        mvc.perform(post(URL).header("X-Service-Token", "otro").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(notificacionUseCase);
    }

    @Test
    void enviar_con_token_200() throws Exception {
        when(notificacionUseCase.enviarNotificacion(any()))
                .thenReturn(new ResultadoNotificacion("ENVIADA", CanalNotificacion.EMAIL, "id-1", "ok"));

        mvc.perform(post(URL).header("X-Service-Token", "token-de-servicio-de-prueba")
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isOk());
    }
}
