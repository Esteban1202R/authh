package com.ecommerce.catalogo.infraestructure.driver_adapters;

import com.ecommerce.catalogo.application.config.RestTemplateConfig;
import com.ecommerce.catalogo.domain.exception.NoEncontradoException;
import com.ecommerce.catalogo.domain.exception.ValidacionNegocioException;
import com.ecommerce.catalogo.infraestructure.driver_adapters.external_repository.UsuarioGatewayImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// catalogo habla con auth usando el token de servicio y entiende sus codigos de error
class UsuarioGatewayImplTest {

    static final String AUTH = "http://auth/api/ecommerce/usuario";

    MockRestServiceServer servidor;
    UsuarioGatewayImpl gateway;

    @BeforeEach
    void preparar() {
        RestTemplate restTemplate = new RestTemplateConfig().restTemplate("token-de-servicio");
        servidor = MockRestServiceServer.bindTo(restTemplate).build();
        gateway = new UsuarioGatewayImpl(restTemplate);
        ReflectionTestUtils.setField(gateway, "authUrl", AUTH);
    }

    @Test
    void buscar_usuario_envia_service_token() {
        servidor.expect(requestTo(AUTH + "/7")).andExpect(header("X-Service-Token", "token-de-servicio"))
                .andRespond(withSuccess("{\"id\":7,\"saldo\":100}", MediaType.APPLICATION_JSON));

        assertThat(gateway.buscarPorIdUsuario(7L).getId()).isEqualTo(7L);
        servidor.verify();
    }

    @Test
    void descontar_envia_service_token() {
        servidor.expect(requestTo(AUTH + "/saldo/descontar/7/50")).andExpect(method(HttpMethod.PUT))
                .andExpect(header("X-Service-Token", "token-de-servicio"))
                .andRespond(withSuccess("{\"id\":7}", MediaType.APPLICATION_JSON));

        gateway.descontarSaldo(7L, new BigDecimal("50"));
        servidor.verify();
    }

    @Test
    void descontar_400_lanza_validacion_con_mensaje() {
        servidor.expect(requestTo(AUTH + "/saldo/descontar/7/50"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Saldo insuficiente\"}"));

        assertThatThrownBy(() -> gateway.descontarSaldo(7L, new BigDecimal("50")))
                .isInstanceOf(ValidacionNegocioException.class).hasMessage("Saldo insuficiente");
    }

    @Test
    void descontar_404_lanza_no_encontrado() {
        servidor.expect(requestTo(AUTH + "/saldo/descontar/7/50"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"El usuario no existe\"}"));

        assertThatThrownBy(() -> gateway.descontarSaldo(7L, new BigDecimal("50")))
                .isInstanceOf(NoEncontradoException.class);
    }
}
