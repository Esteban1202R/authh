package com.ecommerce.catalogo.domain.usecase;

import com.ecommerce.catalogo.domain.exception.NoEncontradoException;
import com.ecommerce.catalogo.domain.exception.ValidacionNegocioException;
import com.ecommerce.catalogo.domain.model.Carrito;
import com.ecommerce.catalogo.domain.model.ItemCarrito;
import com.ecommerce.catalogo.domain.model.Producto;
import com.ecommerce.catalogo.domain.model.Usuario;
import com.ecommerce.catalogo.domain.model.gateway.CarritoGateway;
import com.ecommerce.catalogo.domain.model.gateway.NotificacionGateway;
import com.ecommerce.catalogo.domain.model.gateway.ProductoGateway;
import com.ecommerce.catalogo.domain.model.gateway.UsuarioGateway;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;

@RequiredArgsConstructor
public class CarritoUseCase {

    private static final String ACTIVO = "ACTIVO";
    private static final String PROCESANDO = "PROCESANDO";
    private static final String COMPRADO = "COMPRADO";

    private final CarritoGateway carritoGateway;
    private final ProductoGateway productoGateway;
    private final UsuarioGateway usuarioGateway;
    private final NotificacionGateway notificacionGateway;

    // solo un carrito activo por usuario
    public Carrito crearCarrito(Long idUsuario) {
        Usuario usuario = usuarioGateway.buscarPorIdUsuario(idUsuario);

        if (usuario.getId() == null) {
            throw new NoEncontradoException("El usuario no existe");
        }

        Carrito carritoActivo = carritoGateway.buscarCarritoActivo(idUsuario);

        if (carritoActivo.getId() != null) {
            throw new ValidacionNegocioException("El usuario ya tiene un carrito activo");
        }

        Carrito carrito = new Carrito();
        carrito.setIdUsuario(idUsuario);
        carrito.setEstado(ACTIVO);
        carrito.setTotal(BigDecimal.ZERO);
        carrito.setItems(new ArrayList<>());

        return carritoGateway.guardarCarrito(carrito);
    }

    public Carrito consultarCarrito(Long idUsuario) {
        Carrito carrito = carritoGateway.buscarCarritoActivo(idUsuario);

        if (carrito.getId() == null) {
            throw new NoEncontradoException("El usuario no tiene un carrito activo");
        }

        return carrito;
    }

    // agregar no descuenta stock ni cobra
    public Carrito agregarProducto(Long idUsuario, Long idProducto, Integer cantidad) {
        Carrito carrito = consultarCarrito(idUsuario);
        Producto producto = buscarProductoExistente(idProducto);

        validarCantidad(cantidad);

        ItemCarrito itemExistente = buscarItem(carrito, idProducto);

        // si ya esta el producto, suma la cantidad
        int cantidadFinal = cantidad;
        if (itemExistente != null) {
            cantidadFinal = itemExistente.getCantidad() + cantidad;
        }

        validarStockDisponible(producto, cantidadFinal);

        if (itemExistente != null) {
            itemExistente.setCantidad(cantidadFinal);
            actualizarPrecio(itemExistente, producto);
        } else {
            ItemCarrito item = new ItemCarrito();
            item.setIdProducto(producto.getId());
            item.setCantidad(cantidad);
            actualizarPrecio(item, producto);
            carrito.getItems().add(item);
        }

        calcularTotal(carrito);
        return carritoGateway.guardarCarrito(carrito);
    }

    public Carrito actualizarCantidad(Long idUsuario, Long idProducto, Integer cantidad) {
        Carrito carrito = consultarCarrito(idUsuario);
        Producto producto = buscarProductoExistente(idProducto);

        validarCantidad(cantidad);
        validarStockDisponible(producto, cantidad);

        ItemCarrito item = buscarItem(carrito, idProducto);

        if (item == null) {
            throw new NoEncontradoException("El producto no esta en el carrito");
        }

        item.setCantidad(cantidad);
        actualizarPrecio(item, producto);

        calcularTotal(carrito);
        return carritoGateway.guardarCarrito(carrito);
    }

    public Carrito quitarProducto(Long idUsuario, Long idProducto) {
        Carrito carrito = consultarCarrito(idUsuario);

        ItemCarrito item = buscarItem(carrito, idProducto);

        if (item == null) {
            throw new NoEncontradoException("El producto no esta en el carrito");
        }

        carrito.getItems().remove(item);

        calcularTotal(carrito);
        return carritoGateway.guardarCarrito(carrito);
    }

    // valido todo antes de tocar saldo o stock. Si algo falla despues de cobrar,
    // se deshace lo que ya se hizo para no dejar los dos servicios descuadrados
    public Carrito comprar(Long idUsuario) {
        Carrito carrito = consultarCarrito(idUsuario);

        if (carrito.getItems().isEmpty()) {
            throw new ValidacionNegocioException("El carrito esta vacio");
        }

        Usuario usuario = usuarioGateway.buscarPorIdUsuario(idUsuario);

        if (usuario.getId() == null) {
            throw new NoEncontradoException("El usuario no existe");
        }

        // se cobra con el precio de hoy, no con el que tenia cuando se agrego
        for (ItemCarrito item : carrito.getItems()) {
            Producto producto = buscarProductoExistente(item.getIdProducto());
            validarStockDisponible(producto, item.getCantidad());
            actualizarPrecio(item, producto);
        }

        calcularTotal(carrito);

        if (usuario.getSaldo() == null || usuario.getSaldo().compareTo(carrito.getTotal()) < 0) {
            throw new ValidacionNegocioException("Saldo insuficiente");
        }

        // bloqueo el carrito: si llega otra compra del mismo carrito no se cobra dos veces
        if (!carritoGateway.cambiarEstado(carrito.getId(), ACTIVO, PROCESANDO)) {
            throw new ValidacionNegocioException("La compra de este carrito ya se esta procesando");
        }

        // 1. stock: todo o nada, en una sola transaccion local
        try {
            productoGateway.descontarStock(carrito.getItems());
        } catch (RuntimeException error) {
            carritoGateway.cambiarEstado(carrito.getId(), PROCESANDO, ACTIVO);
            throw error;
        }

        // 2. saldo: lo descuenta auth. Si falla, devuelvo el stock
        try {
            usuarioGateway.descontarSaldo(idUsuario, carrito.getTotal());
        } catch (RuntimeException error) {
            productoGateway.devolverStock(carrito.getItems());
            carritoGateway.cambiarEstado(carrito.getId(), PROCESANDO, ACTIVO);
            throw error;
        }

        // 3. confirmo. Si no se puede guardar, devuelvo el dinero y el stock
        Carrito carritoComprado;
        try {
            carrito.setEstado(COMPRADO);
            carritoComprado = carritoGateway.guardarCarrito(carrito);
        } catch (RuntimeException error) {
            usuarioGateway.recargarSaldo(idUsuario, carrito.getTotal());
            productoGateway.devolverStock(carrito.getItems());
            carritoGateway.cambiarEstado(carrito.getId(), PROCESANDO, ACTIVO);
            throw error;
        }

        notificacionGateway.notificar("Compra Realizada", usuario.getNumerodecelular(), usuario.getCorreo(),
                "Hola " + usuario.getNombre() + ", tu compra por $" + String.format("%,.0f", carritoComprado.getTotal())
                        + " fue realizada con exito");

        return carritoComprado;
    }

    private Producto buscarProductoExistente(Long idProducto) {
        Producto producto = productoGateway.buscarPorIdProducto(idProducto);

        if (producto.getId() == null) {
            throw new NoEncontradoException("El producto no existe");
        }

        return producto;
    }

    private ItemCarrito buscarItem(Carrito carrito, Long idProducto) {
        for (ItemCarrito item : carrito.getItems()) {
            if (item.getIdProducto().equals(idProducto)) {
                return item;
            }
        }
        return null;
    }

    private void validarCantidad(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new ValidacionNegocioException("La cantidad debe ser mayor que cero");
        }
    }

    private void validarStockDisponible(Producto producto, Integer cantidad) {
        if (producto.getStock() < cantidad) {
            throw new ValidacionNegocioException("Stock insuficiente para el producto " + producto.getNombre());
        }
    }

    // precio, nombre y subtotal siempre salen del producto, no del cliente
    private void actualizarPrecio(ItemCarrito item, Producto producto) {
        item.setNombreProducto(producto.getNombre());
        item.setPrecioUnitario(producto.getPrecio());
        item.setSubtotal(producto.getPrecio().multiply(BigDecimal.valueOf(item.getCantidad())));
    }

    // el total se calcula aca, no llega del cliente
    private void calcularTotal(Carrito carrito) {
        BigDecimal total = BigDecimal.ZERO;

        for (ItemCarrito item : carrito.getItems()) {
            total = total.add(item.getSubtotal());
        }

        carrito.setTotal(total);
    }
}
