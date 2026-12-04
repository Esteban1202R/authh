package com.ecommerce.catalogo.infraestructure.driver_adapters.external_repository;

import com.ecommerce.catalogo.domain.exception.NoEncontradoException;
import com.ecommerce.catalogo.domain.exception.ValidacionNegocioException;
import com.ecommerce.catalogo.domain.model.Usuario;
import com.ecommerce.catalogo.domain.model.gateway.UsuarioGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;

// llama a las apis de auth
@Component
@RequiredArgsConstructor
public class UsuarioGatewayImpl implements UsuarioGateway {

    private final RestTemplate restTemplate;

    @Value("${auth.url}")
    private String authUrl;

    @Override
    public Usuario buscarPorIdUsuario(Long idUsuario) {
        try {
            Usuario usuario = restTemplate.getForObject(authUrl + "/" + idUsuario, Usuario.class);

            if (usuario == null) {
                return new Usuario();
            }

            return usuario;
        } catch (HttpClientErrorException.NotFound noEncontrado) {
            return new Usuario();
        } catch (Exception error) {
            throw new RuntimeException("Error al consultar el servicio de autenticacion", error);
        }
    }

    @Override
    public void descontarSaldo(Long idUsuario, BigDecimal monto) {
        cambiarSaldo("descontar", idUsuario, monto);
    }

    @Override
    public void recargarSaldo(Long idUsuario, BigDecimal monto) {
        cambiarSaldo("recargar", idUsuario, monto);
    }

    private void cambiarSaldo(String operacion, Long idUsuario, BigDecimal monto) {
        try {
            restTemplate.exchange(authUrl + "/saldo/" + operacion + "/" + idUsuario + "/" + monto.toPlainString(),
                    HttpMethod.PUT, null, String.class);
        } catch (HttpClientErrorException.BadRequest rechazo) {
            // auth responde 400 con {"error": "..."} cuando rechaza el monto o no hay saldo
            throw new ValidacionNegocioException(mensajeDeError(rechazo));
        } catch (HttpClientErrorException.NotFound noEncontrado) {
            throw new NoEncontradoException("El usuario no existe");
        } catch (HttpClientErrorException error) {
            throw new RuntimeException("No se pudo " + operacion + " el saldo: " + error.getResponseBodyAsString());
        } catch (Exception error) {
            throw new RuntimeException("Error al " + operacion + " el saldo en autenticacion", error);
        }
    }

    private String mensajeDeError(HttpClientErrorException rechazo) {
        Map<?, ?> cuerpo = rechazo.getResponseBodyAs(Map.class);
        return cuerpo != null && cuerpo.get("error") != null ? cuerpo.get("error").toString() : "Operacion rechazada por autenticacion";
    }
}
