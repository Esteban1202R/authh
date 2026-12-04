package com.ecommerce.authh.infraestructure.entry_points;

import com.ecommerce.authh.domain.exception.NoEncontradoException;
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

@RestController
@RequestMapping("/api/ecommerce/usuario")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioUseCase usuarioUseCase;
    private final MapperUsuario mapperUsuario;
    private final JwtService jwtService;
    private final LimiteLogin limiteLogin;

    @PostMapping("/save")
    public ResponseEntity<?> saveUsuario(@RequestBody UsuarioRequest peticion){
        try{
            Usuario usuario = mapperUsuario.toUsuario(peticion);
            Usuario usuarioValidadoGuardado = usuarioUseCase.guardarUsuario(usuario);
            return new ResponseEntity<>(mapperUsuario.toResponse(usuarioValidadoGuardado), HttpStatus.OK);
        } catch (ValidacionNegocioException reglaDeNegocio){
            return new ResponseEntity<>(reglaDeNegocio.getMessage(), HttpStatus.OK);
        }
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
        try{
            usuarioUseCase.eliminarPorIdUsuario(id);
            return ResponseEntity.ok().body("Usuario eliminado exitosamente");
        } catch (NoEncontradoException noExiste) {
            return new ResponseEntity<>(noExiste.getMessage(), HttpStatus.NOT_FOUND);
        }
    }

    @PreAuthorize("@permisos.esDuenoOAdmin(authentication, #peticion.id)")
    @PutMapping("/update")
    public ResponseEntity<?> updateUsuario(@RequestBody UsuarioRequest peticion){
        try{
            Usuario usuario = mapperUsuario.toUsuario(peticion);
            Usuario usuarioValidadActualizado = usuarioUseCase.actualizaUsuario(usuario);
            return new ResponseEntity<>(mapperUsuario.toResponse(usuarioValidadActualizado), HttpStatus.OK);
        } catch (ValidacionNegocioException reglaDeNegocio){
            return new ResponseEntity<>(reglaDeNegocio.getMessage(), HttpStatus.OK);
        } catch (NoEncontradoException noExiste){
            return new ResponseEntity<>(noExiste.getMessage(), HttpStatus.NOT_FOUND);
        }
    }

//el requestbody convierte la informacion del Json a objeto la que se trae de postman

    @PostMapping("/login")
    public ResponseEntity<?> loginUsuario(@RequestBody LoginRequest peticion, HttpServletRequest http){
        String correo = peticion.getCorreo() == null ? "" : peticion.getCorreo().trim().toLowerCase();
        if (!limiteLogin.permitir(http.getRemoteAddr() + "|" + correo)) {
            return new ResponseEntity<>("Demasiados intentos, espera un minuto", HttpStatus.TOO_MANY_REQUESTS);
        }

        try{
            Usuario usuario = usuarioUseCase.loginUsuario(peticion.getCorreo(), peticion.getClave());
            return ResponseEntity.ok(new LoginResponse(jwtService.generar(usuario), "Bearer", jwtService.getSegundosDeVida()));
        } catch (ValidacionNegocioException credencialesMalas){
            return new ResponseEntity<>(credencialesMalas.getMessage(), HttpStatus.UNAUTHORIZED);
        }
    }

    @PreAuthorize("@permisos.esDuenoOAdmin(authentication, #id)")
    @GetMapping("/saldo/{id}")
    public ResponseEntity<?> consultarSaldo(@PathVariable Long id){
        try{
            BigDecimal saldo = usuarioUseCase.consultarSaldo(id);
            return new ResponseEntity<>(saldo, HttpStatus.OK);
        } catch (NoEncontradoException noExiste){
            return new ResponseEntity<>(noExiste.getMessage(), HttpStatus.NOT_FOUND);
        }
    }

    // recargar es dinero nuevo: solo un administrador
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/saldo/recargar/{id}/{monto}")
    public ResponseEntity<?> recargarSaldo(@PathVariable Long id, @PathVariable BigDecimal monto){
        try{
            Usuario usuario = usuarioUseCase.recargarSaldo(id, monto);
            return new ResponseEntity<>(mapperUsuario.toResponse(usuario), HttpStatus.OK);
        } catch (ValidacionNegocioException reglaDeNegocio){
            return new ResponseEntity<>(reglaDeNegocio.getMessage(), HttpStatus.OK);
        } catch (NoEncontradoException noExiste){
            return new ResponseEntity<>(noExiste.getMessage(), HttpStatus.NOT_FOUND);
        }
    }

    // descontar lo pide catalogo al comprar
    @PreAuthorize("hasAnyRole('SERVICE', 'ADMIN')")
    @PutMapping("/saldo/descontar/{id}/{monto}")
    public ResponseEntity<?> descontarSaldo(@PathVariable Long id, @PathVariable BigDecimal monto){
        try{
            Usuario usuario = usuarioUseCase.descontarSaldo(id, monto);
            return new ResponseEntity<>(mapperUsuario.toResponse(usuario), HttpStatus.OK);
        } catch (ValidacionNegocioException reglaDeNegocio){
            return new ResponseEntity<>(reglaDeNegocio.getMessage(), HttpStatus.OK);
        } catch (NoEncontradoException noExiste){
            return new ResponseEntity<>(noExiste.getMessage(), HttpStatus.NOT_FOUND);
        }
    }

}
