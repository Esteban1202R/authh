package com.ecommerce.catalogo.domain.model.gateway;

import com.ecommerce.catalogo.domain.model.ItemCarrito;
import com.ecommerce.catalogo.domain.model.Producto;

import java.util.List;

public interface ProductoGateway {

    Producto guardarProducto(Producto producto);
    Producto buscarPorIdProducto(Long idProducto);
    List<Producto> listarProductos();
    Producto actualizarProducto(Producto producto);
    void eliminarPorIdProducto(Long idProducto);

    // true si el producto aparece en algun carrito (activo o comprado)
    boolean estaEnAlgunCarrito(Long idProducto);

    // descuenta el stock de todos los items o de ninguno
    void descontarStock(List<ItemCarrito> items);
    void devolverStock(List<ItemCarrito> items);
}
