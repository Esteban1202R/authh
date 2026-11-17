package com.ecommerce.catalogo.domain.model.gateway;

import com.ecommerce.catalogo.domain.model.Usuario;

import java.math.BigDecimal;

// lo que necesito de auth
public interface UsuarioGateway {

    Usuario buscarPorIdUsuario(Long idUsuario);
    void descontarSaldo(Long idUsuario, BigDecimal monto);

    // devuelve el dinero si la compra falla despues de cobrar
    void recargarSaldo(Long idUsuario, BigDecimal monto);
}
