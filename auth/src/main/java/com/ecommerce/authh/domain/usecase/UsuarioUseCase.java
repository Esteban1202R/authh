package com.ecommerce.authh.domain.usecase;

import com.ecommerce.authh.domain.exception.NoEncontradoException;
import com.ecommerce.authh.domain.exception.ValidacionNegocioException;
import com.ecommerce.authh.domain.model.Usuario;
import com.ecommerce.authh.domain.model.gateway.EncrypterGateway;
import com.ecommerce.authh.domain.model.gateway.NotificacionGateway;
import com.ecommerce.authh.domain.model.gateway.UsuarioGateway;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.Optional;

@RequiredArgsConstructor

//variaciones mas robustas
//validar el resto sin usar estructuras de control condicional no usar librerias externas
//estoy implementando validaciones de datos sin usar estructuras de control ni librerias porque
// valdidaciones de negocios

public class UsuarioUseCase {

    // todo usuario nuevo es cliente, el rol no lo decide quien se registra
    private static final String ROL_POR_DEFECTO = "USER";

    private final UsuarioGateway usuarioGateway;
    private final EncrypterGateway encrypterGateway;
    private final NotificacionGateway notificacionGateway;

    public Usuario guardarUsuario(Usuario usuario) {

        if (usuario.getCorreo() == null || usuario.getClave() == null || usuario.getEdad() == null){

            throw new ValidacionNegocioException("Hay campos vacios");
        }

        validarEdad(usuario.getEdad());
        validarFormatoCorreo(usuario.getCorreo());
        validarClave(usuario.getClave());
        validarNombre(usuario.getNombre());

        usuario.setCorreo(usuario.getCorreo().trim());
        validarCorreoLibre(usuario.getCorreo(), null);

        String claveEncriptada = encrypterGateway.encrypt(usuario.getClave());
        usuario.setClave(claveEncriptada);

        usuario.setRol(ROL_POR_DEFECTO);

        // saldo en 0
        usuario.setSaldo(BigDecimal.ZERO);

        Usuario usuarioGuardado = usuarioGateway.guardarUsuario(usuario);

        notificacionGateway.notificar("Registro Usuario", usuarioGuardado.getNumerodecelular(),
                usuarioGuardado.getCorreo(),
                "Hola " + usuarioGuardado.getNombre() + ", tu registro en el E-commerce fue exitoso");

        return usuarioGuardado;

    }

    public Usuario buscarPorIdUsuario(Long idUsuario) {
        return usuarioGateway.buscarPorIdUsuario(idUsuario);
    }

    public void eliminarPorIdUsuario(Long idUsuario) {
        Usuario usuarioExistente = usuarioGateway.buscarPorIdUsuario(idUsuario);

        if (usuarioExistente.getId() == null) {
            throw new NoEncontradoException("El usuario no existe");
        }

        usuarioGateway.eliminarPorUsuario(idUsuario);
    }

    // lo que no venga en la peticion se deja como estaba
    public Usuario actualizaUsuario(Usuario usuario) {
        if (usuario.getId() == null) {
            throw new NoEncontradoException("El usuario no existe");
        }

        Usuario usuarioExistente = usuarioGateway.buscarPorIdUsuario(usuario.getId());

        if (usuarioExistente.getId() == null) {
            throw new NoEncontradoException("El usuario no existe");
        }

        if (usuario.getNombre() != null) {
            validarNombre(usuario.getNombre());
            usuarioExistente.setNombre(usuario.getNombre());
        }

        if (usuario.getCorreo() != null) {
            validarFormatoCorreo(usuario.getCorreo());
            validarCorreoLibre(usuario.getCorreo().trim(), usuarioExistente.getId());
            usuarioExistente.setCorreo(usuario.getCorreo().trim());
        }

        if (usuario.getEdad() != null) {
            validarEdad(usuario.getEdad());
            usuarioExistente.setEdad(usuario.getEdad());
        }

        if (usuario.getNumerodecelular() != null) {
            usuarioExistente.setNumerodecelular(usuario.getNumerodecelular());
        }

        // si no mandan clave se conserva la que ya estaba encriptada
        if (usuario.getClave() != null && !usuario.getClave().isBlank()) {
            validarClave(usuario.getClave());
            usuarioExistente.setClave(encrypterGateway.encrypt(usuario.getClave()));
        }

        // el rol y el saldo no se cambian por el CRUD
        return usuarioGateway.ActualizarUsuario(usuarioExistente);
    }

    public BigDecimal consultarSaldo(Long idUsuario) {
        Usuario usuario = usuarioGateway.buscarPorIdUsuario(idUsuario);

        if (usuario.getId() == null) {
            throw new NoEncontradoException("El usuario no existe");
        }

        return usuario.getSaldo();
    }

    public Usuario recargarSaldo(Long idUsuario, BigDecimal monto) {
        buscarUsuarioParaSaldo(idUsuario, monto);

        usuarioGateway.recargarSaldo(idUsuario, monto);

        return usuarioGateway.buscarPorIdUsuario(idUsuario);
    }

    // el descuento se hace en una sola sentencia en la base: si dos compras llegan
    // al mismo tiempo, la segunda no puede dejar el saldo negativo
    public Usuario descontarSaldo(Long idUsuario, BigDecimal monto) {
        buscarUsuarioParaSaldo(idUsuario, monto);

        if (!usuarioGateway.descontarSaldo(idUsuario, monto)) {
            throw new ValidacionNegocioException("Saldo insuficiente");
        }

        return usuarioGateway.buscarPorIdUsuario(idUsuario);
    }


    private Usuario buscarUsuarioParaSaldo(Long idUsuario, BigDecimal monto) {
        Usuario usuario = usuarioGateway.buscarPorIdUsuario(idUsuario);

        if (usuario.getId() == null) {
            throw new NoEncontradoException("El usuario no existe");
        }

        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidacionNegocioException("El monto debe ser mayor que cero");
        }

        if (monto.stripTrailingZeros().scale() > 2) {
            throw new ValidacionNegocioException("El monto no puede tener mas de dos decimales");
        }

        return usuario;
    }

    // devuelve el usuario autenticado; el token lo arma la infraestructura
    public Usuario loginUsuario(String correo, String clave) {
        Usuario usuario = usuarioGateway.buscarPorCorreo(correo);

        if (usuario.getId() == null || !encrypterGateway.checkPass(clave, usuario.getClave())) {
            throw new ValidacionNegocioException("Credenciales incorrectas");
        }

        return usuario;
    }

    private void validarEdad(Integer edad) {
        if (edad < 18) {
            throw new ValidacionNegocioException("Menor de edad");
        }
    }

    // el correo es unico; idPropio sirve para que al actualizar no choque consigo mismo
    private void validarCorreoLibre(String correo, Long idPropio) {
        Usuario otro = usuarioGateway.buscarPorCorreo(correo);

        if (otro.getId() != null && !otro.getId().equals(idPropio)) {
            throw new ValidacionNegocioException("El correo ya esta registrado");
        }
    }

    private void validarFormatoCorreo(String correo) {
        Optional.of(correo)
                .map(String::trim)
                .filter(c -> !c.isEmpty())
                .filter(c -> c.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$"))
                .orElseThrow(() -> new ValidacionNegocioException("El correo no tiene un formato valido"));
    }

    // Clave con longitud minima de 8 caracteres
    private void validarClave(String clave) {
        Optional.of(clave)
                .filter(c -> c.length() >= 8)
                .orElseThrow(() -> new ValidacionNegocioException("La clave debe tener al menos 8 caracteres"));
    }

    // Nombre obligatorio y no vacio
    private void validarNombre(String nombre) {
        Optional.ofNullable(nombre)
                .map(String::trim)
                .filter(n -> !n.isEmpty())
                .orElseThrow(() -> new ValidacionNegocioException("El nombre es obligatorio"));
    }
}
