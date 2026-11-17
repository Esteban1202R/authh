package com.ecommerce.catalogo.domain.model.gateway;

import com.ecommerce.catalogo.domain.model.Carrito;

public interface CarritoGateway {

    Carrito guardarCarrito(Carrito carrito);
    Carrito buscarCarritoActivo(Long idUsuario);
    Carrito buscarPorIdCarrito(Long idCarrito);

    // cambia el estado solo si el carrito sigue en estadoActual; false si otro proceso ya lo cambio
    boolean cambiarEstado(Long idCarrito, String estadoActual, String estadoNuevo);
}
