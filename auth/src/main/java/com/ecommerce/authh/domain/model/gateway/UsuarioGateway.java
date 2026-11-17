package com.ecommerce.authh.domain.model.gateway;

import com.ecommerce.authh.domain.model.Usuario;

import java.math.BigDecimal;

public interface UsuarioGateway {

    Usuario guardarUsuario(Usuario Usuario);
    Usuario buscarPorIdUsuario(Long idUsuario);
    Usuario ActualizarUsuario (Usuario Usuario);
    void eliminarPorUsuario(Long idUsuario);
    Usuario buscarPorCorreo(String correo);

    Usuario guardar(Usuario usuario);

    // false si el saldo no alcanza
    boolean descontarSaldo(Long idUsuario, BigDecimal monto);
    void recargarSaldo(Long idUsuario, BigDecimal monto);
}
