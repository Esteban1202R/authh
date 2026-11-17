package com.ecommerce.catalogo.domain.usecase;

import com.ecommerce.catalogo.domain.model.Producto;
import com.ecommerce.catalogo.domain.exception.NoEncontradoException;
import com.ecommerce.catalogo.domain.exception.ValidacionNegocioException;
import com.ecommerce.catalogo.domain.model.gateway.ProductoGateway;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@RequiredArgsConstructor
public class ProductoUseCase {

    private final ProductoGateway productoGateway;

    public Producto guardarProducto(Producto producto) {
        validarProducto(producto);
        return productoGateway.guardarProducto(producto);
    }

    public Producto buscarPorIdProducto(Long idProducto) {
        return productoGateway.buscarPorIdProducto(idProducto);
    }

    public List<Producto> listarProductos() {
        return productoGateway.listarProductos();
    }

    public Producto actualizarProducto(Producto producto) {
        Producto productoExistente = productoGateway.buscarPorIdProducto(producto.getId());

        if (productoExistente.getId() == null) {
            throw new NoEncontradoException("El producto no existe");
        }

        validarProducto(producto);
        return productoGateway.actualizarProducto(producto);
    }

    public void eliminarPorIdProducto(Long idProducto) {
        Producto productoExistente = productoGateway.buscarPorIdProducto(idProducto);

        if (productoExistente.getId() == null) {
            throw new NoEncontradoException("El producto no existe");
        }

        // los carritos guardan el id del producto, borrarlo dejaria compras sin su producto
        if (productoGateway.estaEnAlgunCarrito(idProducto)) {
            throw new ValidacionNegocioException("No se puede eliminar el producto porque esta en carritos o compras registradas");
        }

        productoGateway.eliminarPorIdProducto(idProducto);
    }

    // reglas del producto
    private void validarProducto(Producto producto) {

        if (producto.getNombre() == null || producto.getNombre().trim().isEmpty()) {
            throw new ValidacionNegocioException("El nombre del producto es obligatorio");
        }

        if (producto.getPrecio() == null || producto.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidacionNegocioException("El precio debe ser mayor que cero");
        }

        if (producto.getPrecio().stripTrailingZeros().scale() > 2) {
            throw new ValidacionNegocioException("El precio no puede tener mas de dos decimales");
        }

        if (producto.getStock() == null || producto.getStock() < 0) {
            throw new ValidacionNegocioException("El stock no puede ser negativo");
        }
    }
}
