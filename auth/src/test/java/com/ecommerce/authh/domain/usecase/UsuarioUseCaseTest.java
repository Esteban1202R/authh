package com.ecommerce.authh.domain.usecase;

import com.ecommerce.authh.domain.exception.NoEncontradoException;
import com.ecommerce.authh.domain.exception.ValidacionNegocioException;
import com.ecommerce.authh.domain.model.Usuario;
import com.ecommerce.authh.domain.model.gateway.EncrypterGateway;
import com.ecommerce.authh.domain.model.gateway.NotificacionGateway;
import com.ecommerce.authh.domain.model.gateway.UsuarioGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioUseCaseTest {

    @Mock
    private UsuarioGateway usuarioGateway;

    @Mock
    private EncrypterGateway encrypterGateway;

    @Mock
    private NotificacionGateway notificacionGateway;

    @InjectMocks
    private UsuarioUseCase useCase;

    // respuestas por defecto para el registro. lenient porque no todas las pruebas las usan
    @BeforeEach
    void setUp() {
        lenient().when(usuarioGateway.buscarPorCorreo(anyString())).thenReturn(new Usuario());
        lenient().when(encrypterGateway.encrypt(anyString())).thenReturn("hash");
        lenient().when(usuarioGateway.guardarUsuario(any())).thenAnswer(i -> {
            Usuario u = i.getArgument(0);
            u.setId(1L);
            return u;
        });
    }

    private Usuario nuevo() {
        return new Usuario(null, "Ana", "ana@t.co", "clave1234", "ADMIN", "3001234567", 25, new BigDecimal("999"));
    }

    private Usuario existente(String saldo) {
        return new Usuario(7L, "Ana", "ana@t.co", "hashViejo", "USER", "3001234567", 25, new BigDecimal(saldo));
    }

    @Test
    void registraConRolUserSaldoCeroYNotifica() {
        Usuario guardado = useCase.guardarUsuario(nuevo());

        assertThat(guardado.getRol()).isEqualTo("USER");
        assertThat(guardado.getSaldo()).isEqualByComparingTo("0");
        assertThat(guardado.getClave()).isEqualTo("hash");
        verify(notificacionGateway).notificar(eq("Registro Usuario"), eq("3001234567"), eq("ana@t.co"), anyString());
    }

    @Test
    void rechazaRegistroSinEdad() {
        Usuario usuario = nuevo();
        usuario.setEdad(null);

        assertThatThrownBy(() -> useCase.guardarUsuario(usuario))
                .isInstanceOf(ValidacionNegocioException.class).hasMessage("Hay campos vacios");
    }

    @Test
    void rechazaMenorDeEdad() {
        Usuario usuario = nuevo();
        usuario.setEdad(17);

        assertThatThrownBy(() -> useCase.guardarUsuario(usuario)).hasMessage("Menor de edad");
    }

    @Test
    void rechazaCorreoRepetido() {
        when(usuarioGateway.buscarPorCorreo("ana@t.co")).thenReturn(existente("0"));

        assertThatThrownBy(() -> useCase.guardarUsuario(nuevo())).hasMessage("El correo ya esta registrado");
        verify(usuarioGateway, never()).guardarUsuario(any());
    }

    @Test
    void actualizarSinClaveConservaClaveRolYSaldo() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("5000"));
        when(usuarioGateway.ActualizarUsuario(any())).thenAnswer(i -> i.getArgument(0));

        Usuario cambios = new Usuario(7L, "Ana Maria", null, null, "ADMIN", null, null, new BigDecimal("1"));
        Usuario actualizado = useCase.actualizaUsuario(cambios);

        assertThat(actualizado.getNombre()).isEqualTo("Ana Maria");
        assertThat(actualizado.getClave()).isEqualTo("hashViejo");
        assertThat(actualizado.getRol()).isEqualTo("USER");
        assertThat(actualizado.getSaldo()).isEqualByComparingTo("5000");
    }

    @Test
    void actualizarUsuarioInexistenteEsNoEncontrado() {
        when(usuarioGateway.buscarPorIdUsuario(99L)).thenReturn(new Usuario());

        assertThatThrownBy(() -> useCase.actualizaUsuario(new Usuario(99L, null, null, null, null, null, null, null)))
                .isInstanceOf(NoEncontradoException.class);
        assertThatThrownBy(() -> useCase.actualizaUsuario(new Usuario()))
                .isInstanceOf(NoEncontradoException.class);
    }

    @Test
    void actualizarConCorreoDeOtroUsuarioSeRechaza() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("0"));
        when(usuarioGateway.buscarPorCorreo("otro@t.co"))
                .thenReturn(new Usuario(8L, "Otro", "otro@t.co", "h", "USER", null, 30, BigDecimal.ZERO));

        Usuario cambios = new Usuario(7L, null, "otro@t.co", null, null, null, null, null);

        assertThatThrownBy(() -> useCase.actualizaUsuario(cambios)).hasMessage("El correo ya esta registrado");
    }

    @Test
    void descontarConSaldoInsuficienteSeRechaza() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("100"));
        when(usuarioGateway.descontarSaldo(7L, new BigDecimal("500"))).thenReturn(false);

        assertThatThrownBy(() -> useCase.descontarSaldo(7L, new BigDecimal("500"))).hasMessage("Saldo insuficiente");
    }

    @Test
    void descontarConSaldoSuficienteDevuelveUsuarioActualizado() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("100"), existente("40"));
        when(usuarioGateway.descontarSaldo(7L, new BigDecimal("60"))).thenReturn(true);

        assertThat(useCase.descontarSaldo(7L, new BigDecimal("60")).getSaldo()).isEqualByComparingTo("40");
    }

    @Test
    void montoCeroNegativoOConMuchosDecimalesSeRechaza() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("100"));

        assertThatThrownBy(() -> useCase.recargarSaldo(7L, new BigDecimal("-50"))).hasMessage("El monto debe ser mayor que cero");
        assertThatThrownBy(() -> useCase.recargarSaldo(7L, BigDecimal.ZERO)).hasMessage("El monto debe ser mayor que cero");
        assertThatThrownBy(() -> useCase.recargarSaldo(7L, new BigDecimal("1.005")))
                .hasMessage("El monto no puede tener mas de dos decimales");
        verify(usuarioGateway, never()).recargarSaldo(any(), any());
    }

    @Test
    void saldoDeUsuarioInexistenteEsNoEncontrado() {
        when(usuarioGateway.buscarPorIdUsuario(99L)).thenReturn(new Usuario());

        assertThatThrownBy(() -> useCase.consultarSaldo(99L)).isInstanceOf(NoEncontradoException.class);
        assertThatThrownBy(() -> useCase.recargarSaldo(99L, BigDecimal.TEN)).isInstanceOf(NoEncontradoException.class);
    }

    @Test
    void rechazaRegistroSinCorreoOSinClave() {
        Usuario sinCorreo = nuevo();
        sinCorreo.setCorreo(null);
        Usuario sinClave = nuevo();
        sinClave.setClave(null);

        assertThatThrownBy(() -> useCase.guardarUsuario(sinCorreo)).hasMessage("Hay campos vacios");
        assertThatThrownBy(() -> useCase.guardarUsuario(sinClave)).hasMessage("Hay campos vacios");
    }

    @Test
    void rechazaCorreoMalEscritoClaveCortaYNombreVacio() {
        Usuario correoMalo = nuevo();
        correoMalo.setCorreo("ana@");
        Usuario claveCorta = nuevo();
        claveCorta.setClave("123");
        Usuario sinNombre = nuevo();
        sinNombre.setNombre("   ");

        assertThatThrownBy(() -> useCase.guardarUsuario(correoMalo)).hasMessage("El correo no tiene un formato valido");
        assertThatThrownBy(() -> useCase.guardarUsuario(claveCorta)).hasMessage("La clave debe tener al menos 8 caracteres");
        assertThatThrownBy(() -> useCase.guardarUsuario(sinNombre)).hasMessage("El nombre es obligatorio");
    }

    @Test
    void buscarPorIdDevuelveLoQueTraeElGateway() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("10"));

        assertThat(useCase.buscarPorIdUsuario(7L).getNombre()).isEqualTo("Ana");
    }

    @Test
    void eliminaUsuarioExistente() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("0"));

        useCase.eliminarPorIdUsuario(7L);

        verify(usuarioGateway).eliminarPorUsuario(7L);
    }

    @Test
    void eliminarUsuarioInexistenteEsNoEncontrado() {
        when(usuarioGateway.buscarPorIdUsuario(99L)).thenReturn(new Usuario());

        assertThatThrownBy(() -> useCase.eliminarPorIdUsuario(99L)).isInstanceOf(NoEncontradoException.class);
        verify(usuarioGateway, never()).eliminarPorUsuario(any());
    }

    @Test
    void actualizarTodosLosCamposEncriptaLaClaveNueva() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("5000"));
        when(usuarioGateway.ActualizarUsuario(any())).thenAnswer(i -> i.getArgument(0));
        // el correo es el suyo: no debe chocar consigo mismo
        when(usuarioGateway.buscarPorCorreo("ana@t.co")).thenReturn(existente("5000"));
        when(encrypterGateway.encrypt("claveNueva1")).thenReturn("hashNuevo");

        Usuario cambios = new Usuario(7L, "Ana Maria", " ana@t.co ", "claveNueva1", null, "3109998877", 30, null);
        Usuario actualizado = useCase.actualizaUsuario(cambios);

        assertThat(actualizado.getCorreo()).isEqualTo("ana@t.co");
        assertThat(actualizado.getEdad()).isEqualTo(30);
        assertThat(actualizado.getNumerodecelular()).isEqualTo("3109998877");
        assertThat(actualizado.getClave()).isEqualTo("hashNuevo");
    }

    @Test
    void actualizarConClaveEnBlancoConservaLaAnterior() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("0"));
        when(usuarioGateway.ActualizarUsuario(any())).thenAnswer(i -> i.getArgument(0));

        Usuario actualizado = useCase.actualizaUsuario(new Usuario(7L, null, null, "  ", null, null, null, null));

        assertThat(actualizado.getClave()).isEqualTo("hashViejo");
        verify(encrypterGateway, never()).encrypt(anyString());
    }

    @Test
    void actualizarConEdadMenorSeRechaza() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("0"));

        assertThatThrownBy(() -> useCase.actualizaUsuario(new Usuario(7L, null, null, null, null, null, 15, null)))
                .hasMessage("Menor de edad");
    }

    @Test
    void consultaElSaldo() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("1234.50"));

        assertThat(useCase.consultarSaldo(7L)).isEqualByComparingTo("1234.50");
    }

    @Test
    void recargaElSaldo() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("100"), existente("350"));

        Usuario usuario = useCase.recargarSaldo(7L, new BigDecimal("250"));

        verify(usuarioGateway).recargarSaldo(7L, new BigDecimal("250"));
        assertThat(usuario.getSaldo()).isEqualByComparingTo("350");
    }

    @Test
    void recargarSinMontoSeRechaza() {
        when(usuarioGateway.buscarPorIdUsuario(7L)).thenReturn(existente("100"));

        assertThatThrownBy(() -> useCase.recargarSaldo(7L, null)).hasMessage("El monto debe ser mayor que cero");
    }

    @Test
    void loginCorrecto() {
        when(usuarioGateway.buscarPorCorreo("ana@t.co")).thenReturn(existente("0"));
        when(encrypterGateway.checkPass("clave1234", "hashViejo")).thenReturn(true);

        assertThat(useCase.loginUsuario("ana@t.co", "clave1234")).isEqualTo("Usuario logueado exitosamente");
    }

    @Test
    void loginConCorreoInexistenteOClaveMalaSeRechaza() {
        when(usuarioGateway.buscarPorCorreo("ana@t.co")).thenReturn(existente("0"));
        when(encrypterGateway.checkPass("mala", "hashViejo")).thenReturn(false);

        assertThatThrownBy(() -> useCase.loginUsuario("nadie@t.co", "clave1234")).hasMessage("Credenciales incorrectas");
        assertThatThrownBy(() -> useCase.loginUsuario("ana@t.co", "mala")).hasMessage("Credenciales incorrectas");
    }
}
