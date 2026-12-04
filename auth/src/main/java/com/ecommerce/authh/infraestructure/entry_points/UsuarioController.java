package com.ecommerce.authh.infraestructure.entry_points;

import com.ecommerce.authh.domain.exception.ValidacionNegocioException;
import com.ecommerce.authh.domain.model.Usuario;
import com.ecommerce.authh.domain.usecase.UsuarioUseCase;
import com.ecommerce.authh.infraestructure.entry_points.dto.LoginRequest;
import com.ecommerce.authh.infraestructure.entry_points.dto.LoginResponse;
import com.ecommerce.authh.infraestructure.entry_points.dto.UsuarioRequest;
import com.ecommerce.authh.infraestructure.entry_points.dto.UsuarioResponse;
import com.ecommerce.authh.infraestructure.mapper.MapperUsuario;
import com.ecommerce.authh.infraestructure.security.JwtService;
import com.ecommerce.authh.infraestructure.security.LimiteLogin;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/ecommerce/usuario")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioUseCase usuarioUseCase;
    private final MapperUsuario mapperUsuario;
    private final JwtService jwtService;
    private final LimiteLogin limiteLogin;

    // los rechazos de negocio los traduce ManejadorErrores a 400/404/409
    @PostMapping("/save")
    public ResponseEntity<UsuarioResponse> saveUsuario(@RequestBody UsuarioRequest peticion){
        Usuario usuarioValidadoGuardado = usuarioUseCase.guardarUsuario(mapperUsuario.toUsuario(peticion));
        return ResponseEntity.ok(mapperUsuario.toResponse(usuarioValidadoGuardado));
    }

    @PreAuthorize("@permisos.esDuenoOAdmin(authentication, #id) or hasRole('SERVICE')")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> findByIdUsuario(@PathVariable Long id){
        Usuario usuarioValidadoEncontrado = usuarioUseCase.buscarPorIdUsuario(id);

        if(usuarioValidadoEncontrado.getId() != null){
            return new ResponseEntity<>(mapperUsuario.toResponse(usuarioValidadoEncontrado), HttpStatus.OK);
        }

        return new ResponseEntity<>(mapperUsuario.toResponse(usuarioValidadoEncontrado), HttpStatus.NOT_FOUND);
    }

    @PreAuthorize("@permisos.esDuenoOAdmin(authentication, #id)")
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteById(@PathVariable Long id){
        usuarioUseCase.eliminarPorIdUsuario(id);
        return ResponseEntity.ok().body("Usuario eliminado exitosamente");
    }

    @PreAuthorize("@permisos.esDuenoOAdmin(authentication, #peticion.id)")
    @PutMapping("/update")
    public ResponseEntity<UsuarioResponse> updateUsuario(@RequestBody UsuarioRequest peticion){
        Usuario usuarioValidadActualizado = usuarioUseCase.actualizaUsuario(mapperUsuario.toUsuario(peticion));
        return ResponseEntity.ok(mapperUsuario.toResponse(usuarioValidadActualizado));
    }

//el requestbody convierte la informacion del Json a objeto la que se trae de postman

    @PostMapping("/login")
    public ResponseEntity<?> loginUsuario(@RequestBody LoginRequest peticion, HttpServletRequest http){
        String correo = peticion.getCorreo() == null ? "" : peticion.getCorreo().trim().toLowerCase();
        if (!limiteLogin.permitir(http.getRemoteAddr() + "|" + correo)) {
            return new ResponseEntity<>(Map.of("error", "Demasiados intentos, espera un minuto"), HttpStatus.TOO_MANY_REQUESTS);
        }

        try{
            Usuario usuario = usuarioUseCase.loginUsuario(peticion.getCorreo(), peticion.getClave());
            return ResponseEntity.ok(new LoginResponse(jwtService.generar(usuario), "Bearer", jwtService.getSegundosDeVida()));
        } catch (ValidacionNegocioException credencialesMalas){
            return new ResponseEntity<>(Map.of("error", credencialesMalas.getMessage()), HttpStatus.UNAUTHORIZED);
        }
    }

    @PreAuthorize("@permisos.esDuenoOAdmin(authentication, #id)")
    @GetMapping("/saldo/{id}")
    public ResponseEntity<BigDecimal> consultarSaldo(@PathVariable Long id){
        return ResponseEntity.ok(usuarioUseCase.consultarSaldo(id));
    }

    // recargar: un administrador, o catalogo cuando devuelve el dinero de una compra que fallo
    @PreAuthorize("hasAnyRole('SERVICE', 'ADMIN')")
    @PutMapping("/saldo/recargar/{id}/{monto}")
    public ResponseEntity<UsuarioResponse> recargarSaldo(@PathVariable Long id, @PathVariable BigDecimal monto){
        return ResponseEntity.ok(mapperUsuario.toResponse(usuarioUseCase.recargarSaldo(id, monto)));
    }

    // descontar lo pide catalogo al comprar
    @PreAuthorize("hasAnyRole('SERVICE', 'ADMIN')")
    @PutMapping("/saldo/descontar/{id}/{monto}")
    public ResponseEntity<UsuarioResponse> descontarSaldo(@PathVariable Long id, @PathVariable BigDecimal monto){
        return ResponseEntity.ok(mapperUsuario.toResponse(usuarioUseCase.descontarSaldo(id, monto)));
    }

}
