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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarritoUseCaseTest {

    @Mock
    private CarritoGateway carritoGateway;

    @Mock
    private ProductoGateway productoGateway;

    @Mock
    private UsuarioGateway usuarioGateway;

    @Mock
    private NotificacionGateway notificacionGateway;

    @InjectMocks
    private CarritoUseCase useCase;

    // datos por defecto: el mouse y los audifonos de la guia. lenient porque no todas las pruebas los usan
    @BeforeEach
    void setUp() {
        lenient().when(carritoGateway.guardarCarrito(any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(carritoGateway.cambiarEstado(any(), anyString(), anyString())).thenReturn(true);
        lenient().when(productoGateway.buscarPorIdProducto(1L)).thenReturn(producto(1L, "Mouse", "45000", 10));
        lenient().when(productoGateway.buscarPorIdProducto(2L)).thenReturn(producto(2L, "Audifonos", "80000", 5));
    }

    private Producto producto(Long id, String nombre, String precio, int stock) {
        return new Producto(id, nombre, "", new BigDecimal(precio), stock, null);
    }

    private Usuario usuario(String saldo) {
        return new Usuario(7L, "Ana", "ana@t.co", "3001234567", new BigDecimal(saldo));
    }

    private ItemCarrito item(Long idProducto, int cantidad, String precio) {
        BigDecimal p = new BigDecimal(precio);
        return new ItemCarrito(null, idProducto, "x", cantidad, p, p.multiply(BigDecimal.valueOf(cantidad)));
    }

    // el ejemplo de la guia: 2 mouse de 45.000 y 1 audifonos de 80.000 = 170.000
    private Carrito carritoDeLaGuia() {
        List<ItemCarrito> items = new ArrayList<>(List.of(item(1L, 2, "45000"), item(2L, 1, "80000")));
        Carrito carrito = new Carrito(3L, 7L, "ACTIVO", new BigDecimal("170000"), items);
        when(carritoGateway.buscarCarritoActivo(7L)).thenReturn(carrito);
        return carrito;
    }

    @Test
    void compraValidaDescuentaStockYSaldoYQuedaComprado() {
        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("250000"));

        Carrito comprado = useCase.comprar(7L);

        assertThat(comprado.getEstado()).isEqualTo("COMPRADO");
        assertThat(comprado.getTotal()).isEqualByComparingTo("170000");
        verify(productoGateway).descontarStock(comprado.getItems());
        verify(usuarioGateway).descontarSaldo(7L, new BigDecimal("170000"));
        verify(notificacionGateway).notificar(eq("Compra Realizada"), eq("3001234567"), eq("ana@t.co"), anyString());
    }

    @Test
    void saldoInsuficienteNoTocaNiSaldoNiStock() {
        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("100000"));

        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("Saldo insuficiente");
        verify(productoGateway, never()).descontarStock(any());
        verify(usuarioGateway, never()).descontarSaldo(any(), any());
    }

    @Test
    void sinStockSeRechazaSinCobrar() {
        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("250000"));
        when(productoGateway.buscarPorIdProducto(2L)).thenReturn(producto(2L, "Audifonos", "80000", 0));

        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("Stock insuficiente para el producto Audifonos");
        verify(usuarioGateway, never()).descontarSaldo(any(), any());
    }

    @Test
    void carritoYaEnProcesoNoSeCobraDosVeces() {
        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("250000"));
        when(carritoGateway.cambiarEstado(3L, "ACTIVO", "PROCESANDO")).thenReturn(false);

        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("La compra de este carrito ya se esta procesando");
        verify(usuarioGateway, never()).descontarSaldo(any(), any());
    }

    @Test
    void siFallaElCobroSeDevuelveElStockYElCarritoVuelveAActivo() {
        Carrito carrito = carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("250000"));
        doThrow(new RuntimeException("auth caido")).when(usuarioGateway).descontarSaldo(any(), any());

        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("auth caido");
        verify(productoGateway).devolverStock(carrito.getItems());
        verify(carritoGateway).cambiarEstado(3L, "PROCESANDO", "ACTIVO");
    }

    @Test
    void siNoSeAlcanzaAGuardarSeDevuelveDineroYStock() {
        Carrito carrito = carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("250000"));
        when(carritoGateway.guardarCarrito(any())).thenThrow(new RuntimeException("base caida"));

        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("base caida");
        verify(usuarioGateway).recargarSaldo(7L, new BigDecimal("170000"));
        verify(productoGateway).devolverStock(carrito.getItems());
    }

    @Test
    void seCobraConElPrecioActualDelProducto() {
        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("250000"));
        when(productoGateway.buscarPorIdProducto(1L)).thenReturn(producto(1L, "Mouse", "50000", 10));

        assertThat(useCase.comprar(7L).getTotal()).isEqualByComparingTo("180000");
    }

    @Test
    void carritoVacioSeRechaza() {
        when(carritoGateway.buscarCarritoActivo(7L))
                .thenReturn(new Carrito(3L, 7L, "ACTIVO", BigDecimal.ZERO, new ArrayList<>()));

        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("El carrito esta vacio");
    }

    @Test
    void agregarElMismoProductoSumaCantidadSinDuplicar() {
        Carrito carrito = new Carrito(3L, 7L, "ACTIVO", BigDecimal.ZERO, new ArrayList<>());
        when(carritoGateway.buscarCarritoActivo(7L)).thenReturn(carrito);

        useCase.agregarProducto(7L, 1L, 1);
        Carrito resultado = useCase.agregarProducto(7L, 1L, 2);

        assertThat(resultado.getItems()).hasSize(1);
        assertThat(resultado.getItems().get(0).getCantidad()).isEqualTo(3);
        assertThat(resultado.getTotal()).isEqualByComparingTo("135000");
    }

    @Test
    void agregarCantidadCeroOMasQueElStockSeRechaza() {
        when(carritoGateway.buscarCarritoActivo(7L))
                .thenReturn(new Carrito(3L, 7L, "ACTIVO", BigDecimal.ZERO, new ArrayList<>()));

        assertThatThrownBy(() -> useCase.agregarProducto(7L, 1L, 0)).isInstanceOf(ValidacionNegocioException.class);
        assertThatThrownBy(() -> useCase.agregarProducto(7L, 1L, 11)).hasMessage("Stock insuficiente para el producto Mouse");
    }

    @Test
    void crearCarritoParaUsuarioInexistenteOConCarritoActivoSeRechaza() {
        when(usuarioGateway.buscarPorIdUsuario(999L)).thenReturn(new Usuario());
        assertThatThrownBy(() -> useCase.crearCarrito(999L)).isInstanceOf(NoEncontradoException.class);

        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("0"));
        assertThatThrownBy(() -> useCase.crearCarrito(7L)).hasMessage("El usuario ya tiene un carrito activo");
    }

    @Test
    void creaCarritoActivoEnCero() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("0"));
        when(carritoGateway.buscarCarritoActivo(7L)).thenReturn(new Carrito());

        Carrito carrito = useCase.crearCarrito(7L);

        assertThat(carrito.getEstado()).isEqualTo("ACTIVO");
        assertThat(carrito.getIdUsuario()).isEqualTo(7L);
        assertThat(carrito.getTotal()).isEqualByComparingTo("0");
        assertThat(carrito.getItems()).isEmpty();
    }

    @Test
    void consultarSinCarritoActivoEsNoEncontrado() {
        when(carritoGateway.buscarCarritoActivo(7L)).thenReturn(new Carrito());

        assertThatThrownBy(() -> useCase.consultarCarrito(7L)).hasMessage("El usuario no tiene un carrito activo");
    }

    @Test
    void agregarProductoInexistenteEsNoEncontrado() {
        carritoDeLaGuia();
        when(productoGateway.buscarPorIdProducto(9L)).thenReturn(new Producto());

        assertThatThrownBy(() -> useCase.agregarProducto(7L, 9L, 1)).hasMessage("El producto no existe");
    }

    @Test
    void actualizarCantidadRecalculaSubtotalYTotal() {
        carritoDeLaGuia();

        Carrito carrito = useCase.actualizarCantidad(7L, 2L, 3);

        assertThat(carrito.getItems().get(1).getSubtotal()).isEqualByComparingTo("240000");
        assertThat(carrito.getTotal()).isEqualByComparingTo("330000");
    }

    @Test
    void actualizarCantidadDeProductoQueNoEstaEnElCarrito() {
        when(carritoGateway.buscarCarritoActivo(7L))
                .thenReturn(new Carrito(3L, 7L, "ACTIVO", BigDecimal.ZERO, new ArrayList<>()));

        assertThatThrownBy(() -> useCase.actualizarCantidad(7L, 1L, 1)).hasMessage("El producto no esta en el carrito");
    }

    @Test
    void quitarProductoRecalculaElTotal() {
        carritoDeLaGuia();

        Carrito carrito = useCase.quitarProducto(7L, 1L);

        assertThat(carrito.getItems()).hasSize(1);
        assertThat(carrito.getTotal()).isEqualByComparingTo("80000");
    }

    @Test
    void quitarProductoQueNoEstaEnElCarrito() {
        carritoDeLaGuia();

        assertThatThrownBy(() -> useCase.quitarProducto(7L, 9L)).hasMessage("El producto no esta en el carrito");
    }

    @Test
    void comprarConUsuarioInexistenteOSinSaldo() {
        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(new Usuario());
        assertThatThrownBy(() -> useCase.comprar(7L)).isInstanceOf(NoEncontradoException.class);

        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(new Usuario(7L, "Ana", "ana@t.co", null, null));
        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("Saldo insuficiente");
        verify(productoGateway, never()).descontarStock(any());
    }

    @Test
    void siOtroSeLlevaElStockAlMomentoDeComprarNoSeCobra() {
        carritoDeLaGuia();
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(usuario("250000"));
        doThrow(new ValidacionNegocioException("Stock insuficiente para el producto Mouse"))
                .when(productoGateway).descontarStock(any());

        assertThatThrownBy(() -> useCase.comprar(7L)).hasMessage("Stock insuficiente para el producto Mouse");
        verify(usuarioGateway, never()).descontarSaldo(any(), any());
        verify(carritoGateway).cambiarEstado(3L, "PROCESANDO", "ACTIVO");
    }
}
