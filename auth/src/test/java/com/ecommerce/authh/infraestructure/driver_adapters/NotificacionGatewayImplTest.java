package com.ecommerce.authh.infraestructure.driver_adapters;

import com.ecommerce.authh.application.RestTemplateConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// el registro sigue notificando: auth llama a notificacion con el token de servicio
class NotificacionGatewayImplTest {

    @Test
    void notificar_envia_service_token() {
        RestTemplate restTemplate = new RestTemplateConfig().restTemplate("token-de-servicio");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(restTemplate).build();
        NotificacionGatewayImpl gateway = new NotificacionGatewayImpl(restTemplate);
        ReflectionTestUtils.setField(gateway, "notificacionUrl", "http://notif/api/ecommerce/notificacion");

        servidor.expect(requestTo("http://notif/api/ecommerce/notificacion/enviar")).andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Service-Token", "token-de-servicio"))
                .andRespond(withSuccess("{\"estado\":\"ENVIADA\"}", MediaType.APPLICATION_JSON));

        gateway.notificar("Registro Usuario", null, "ana@t.co", "hola");
        servidor.verify();
    }
}
