package com.ecommerce.catalogo.infraestructure.entry_points;

import com.ecommerce.catalogo.domain.model.Carrito;
import com.ecommerce.catalogo.domain.model.Producto;
import com.ecommerce.catalogo.domain.usecase.CarritoUseCase;
import com.ecommerce.catalogo.domain.usecase.ProductoUseCase;
import com.ecommerce.catalogo.infraestructure.entry_points.carrito.CarritoController;
import com.ecommerce.catalogo.infraestructure.entry_points.producto.ProductoController;
import com.ecommerce.catalogo.infraestructure.mapper.MapperCarrito;
import com.ecommerce.catalogo.infraestructure.mapper.MapperProducto;
import com.ecommerce.catalogo.infraestructure.security.Permisos;
import com.ecommerce.catalogo.infraestructure.security.SecurityConfig;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// H-03 (comprar a nombre de otro) y H-04 (productos sin autenticacion)
@WebMvcTest({CarritoController.class, ProductoController.class})
@Import({SecurityConfig.class, Permisos.class, MapperCarrito.class, MapperProducto.class})
@TestPropertySource(properties = "seguridad.jwt.secret=" + CatalogoSeguridadTest.SECRETO)
class CatalogoSeguridadTest {

    static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    CarritoUseCase carritoUseCase;

    @MockitoBean
    ProductoUseCase productoUseCase;

    // el mismo formato de token que emite auth
    String bearer(long id, String rol) {
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(new SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(String.valueOf(id)).claim("rol", rol)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    Carrito carrito(long idUsuario) {
        Carrito carrito = new Carrito();
        carrito.setIdUsuario(idUsuario);
        return carrito;
    }

    @Test
    void comprar_sin_token_401() throws Exception {
        mvc.perform(post("/api/ecommerce/carrito/comprar/7")).andExpect(status().isUnauthorized());
    }

    @Test
    void comprar_carrito_de_otro_403() throws Exception {
        mvc.perform(post("/api/ecommerce/carrito/comprar/7").header("Authorization", bearer(8, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void ver_carrito_de_otro_403() throws Exception {
        mvc.perform(get("/api/ecommerce/carrito/7").header("Authorization", bearer(8, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void comprar_carrito_propio_200() throws Exception {
        when(carritoUseCase.comprar(7L)).thenReturn(carrito(7));

        mvc.perform(post("/api/ecommerce/carrito/comprar/7").header("Authorization", bearer(7, "USER")))
                .andExpect(status().isOk());
    }

    @Test
    void listar_productos_sin_token_200() throws Exception {
        when(productoUseCase.listarProductos()).thenReturn(List.of());

        mvc.perform(get("/api/ecommerce/producto/all")).andExpect(status().isOk());
    }

    @Test
    void crear_producto_sin_token_401() throws Exception {
        mvc.perform(post("/api/ecommerce/producto/save").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crear_producto_como_user_403() throws Exception {
        mvc.perform(post("/api/ecommerce/producto/save").header("Authorization", bearer(7, "USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void crear_producto_como_admin_200() throws Exception {
        when(productoUseCase.guardarProducto(any()))
                .thenReturn(new Producto(1L, "Mouse", "Mouse inalambrico", new BigDecimal("50000"), 10, null));

        mvc.perform(post("/api/ecommerce/producto/save").header("Authorization", bearer(1, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Mouse\",\"descripcion\":\"Mouse inalambrico\",\"precio\":50000,\"stock\":10}"))
                .andExpect(status().isOk());
    }
}
