package com.ecommerce.catalogo.domain.usecase;

import com.ecommerce.catalogo.domain.exception.NoEncontradoException;
import com.ecommerce.catalogo.domain.model.Producto;
import com.ecommerce.catalogo.domain.model.gateway.ProductoGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductoUseCaseTest {

    private ProductoGateway productoGateway;
    private ProductoUseCase useCase;

    @BeforeEach
    void setUp() {
        productoGateway = mock(ProductoGateway.class);
        useCase = new ProductoUseCase(productoGateway);
    }

    @Test
    void precioCeroNegativoOConTresDecimalesSeRechaza() {
        assertThatThrownBy(() -> useCase.guardarProducto(new Producto(null, "Mouse", "", BigDecimal.ZERO, 5, null)))
                .hasMessage("El precio debe ser mayor que cero");
        assertThatThrownBy(() -> useCase.guardarProducto(new Producto(null, "Mouse", "", new BigDecimal("10.555"), 5, null)))
                .hasMessage("El precio no puede tener mas de dos decimales");
        verify(productoGateway, never()).guardarProducto(any());
    }

    @Test
    void stockNegativoSeRechaza() {
        assertThatThrownBy(() -> useCase.guardarProducto(new Producto(null, "Mouse", "", BigDecimal.TEN, -1, null)))
                .hasMessage("El stock no puede ser negativo");
    }

    @Test
    void noSeEliminaUnProductoQueEstaEnCarritos() {
        when(productoGateway.buscarPorIdProducto(1L)).thenReturn(new Producto(1L, "Mouse", "", BigDecimal.TEN, 5, null));
        when(productoGateway.estaEnAlgunCarrito(1L)).thenReturn(true);

        assertThatThrownBy(() -> useCase.eliminarPorIdProducto(1L))
                .hasMessage("No se puede eliminar el producto porque esta en carritos o compras registradas");
        verify(productoGateway, never()).eliminarPorIdProducto(any());
    }

    @Test
    void eliminarProductoInexistenteEsNoEncontrado() {
        when(productoGateway.buscarPorIdProducto(9L)).thenReturn(new Producto());

        assertThatThrownBy(() -> useCase.eliminarPorIdProducto(9L)).isInstanceOf(NoEncontradoException.class);
    }

    private Producto mouse() {
        return new Producto(1L, "Mouse", "Bluetooth", new BigDecimal("45000"), 10, null);
    }

    @Test
    void guardaProductoValido() {
        when(productoGateway.guardarProducto(any())).thenAnswer(i -> i.getArgument(0));

        assertThat(useCase.guardarProducto(mouse()).getNombre()).isEqualTo("Mouse");
    }

    @Test
    void nombrePrecioOStockVaciosSeRechazan() {
        assertThatThrownBy(() -> useCase.guardarProducto(new Producto(null, null, "", BigDecimal.TEN, 1, null)))
                .hasMessage("El nombre del producto es obligatorio");
        assertThatThrownBy(() -> useCase.guardarProducto(new Producto(null, "  ", "", BigDecimal.TEN, 1, null)))
                .hasMessage("El nombre del producto es obligatorio");
        assertThatThrownBy(() -> useCase.guardarProducto(new Producto(null, "Mouse", "", null, 1, null)))
                .hasMessage("El precio debe ser mayor que cero");
        assertThatThrownBy(() -> useCase.guardarProducto(new Producto(null, "Mouse", "", BigDecimal.TEN, null, null)))
                .hasMessage("El stock no puede ser negativo");
    }

    @Test
    void buscaYListaProductos() {
        when(productoGateway.buscarPorIdProducto(1L)).thenReturn(mouse());
        when(productoGateway.listarProductos()).thenReturn(List.of(mouse()));

        assertThat(useCase.buscarPorIdProducto(1L).getId()).isEqualTo(1L);
        assertThat(useCase.listarProductos()).hasSize(1);
    }

    @Test
    void actualizaProductoExistente() {
        when(productoGateway.buscarPorIdProducto(1L)).thenReturn(mouse());
        when(productoGateway.actualizarProducto(any())).thenAnswer(i -> i.getArgument(0));

        Producto cambios = mouse();
        cambios.setPrecio(new BigDecimal("50000"));

        assertThat(useCase.actualizarProducto(cambios).getPrecio()).isEqualByComparingTo("50000");
    }

    @Test
    void actualizarProductoInexistenteEsNoEncontrado() {
        when(productoGateway.buscarPorIdProducto(1L)).thenReturn(new Producto());

        assertThatThrownBy(() -> useCase.actualizarProducto(mouse())).isInstanceOf(NoEncontradoException.class);
        verify(productoGateway, never()).actualizarProducto(any());
    }

    @Test
    void eliminaProductoSinCarritos() {
        when(productoGateway.buscarPorIdProducto(1L)).thenReturn(mouse());
        when(productoGateway.estaEnAlgunCarrito(1L)).thenReturn(false);

        useCase.eliminarPorIdProducto(1L);

        verify(productoGateway).eliminarPorIdProducto(1L);
    }
}
