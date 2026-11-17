package com.ecommerce.notificacion.domain.usecase;

import com.ecommerce.notificacion.domain.model.CanalNotificacion;
import com.ecommerce.notificacion.domain.model.Notificacion;
import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;
import com.ecommerce.notificacion.domain.model.gateway.EmailGateway;
import com.ecommerce.notificacion.domain.model.gateway.SmsGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificacionUseCaseTest {

    private SmsGateway smsGateway;
    private EmailGateway emailGateway;
    private NotificacionUseCase useCase;

    @BeforeEach
    void setUp() {
        smsGateway = mock(SmsGateway.class);
        emailGateway = mock(EmailGateway.class);
        useCase = new NotificacionUseCase(smsGateway, emailGateway);
    }

    @Test
    void smsAgregaIndicativoDeColombia() {
        ResultadoNotificacion ok = new ResultadoNotificacion("ACEPTADA_POR_PROVEEDOR", CanalNotificacion.SMS, "SM1", "");
        when(smsGateway.enviarSms("+573001234567", "Hola")).thenReturn(ok);

        Notificacion n = new Notificacion("Prueba", null, "300 123 4567", "Hola", CanalNotificacion.SMS);

        assertThat(useCase.enviarNotificacion(n)).isSameAs(ok);
    }

    @Test
    void emailUsaElTipoComoAsunto() {
        Notificacion n = new Notificacion("Compra Realizada", " ana@t.co ", null, "Gracias", CanalNotificacion.EMAIL);

        useCase.enviarNotificacion(n);

        verify(emailGateway).enviarEmail("ana@t.co", "E-commerce - Compra Realizada", "Gracias");
    }

    @Test
    void validacionesDeMensajeTelefonoCorreoYCanal() {
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, null, "3001234567", " ", CanalNotificacion.SMS)))
                .hasMessage("El mensaje es obligatorio");
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, null, "abc", "Hola", CanalNotificacion.SMS)))
                .hasMessage("El telefono no tiene un formato valido");
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, null, null, "Hola", CanalNotificacion.EMAIL)))
                .hasMessage("El correo es obligatorio para enviar EMAIL");
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, "ana@", null, "Hola", CanalNotificacion.EMAIL)))
                .hasMessage("El correo no tiene un formato valido");
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, null, null, "Hola", null)))
                .hasMessage("Canal de notificacion invalido");
    }

    @Test
    void sinNotificacionOSinMensajeSeRechaza() {
        assertThatThrownBy(() -> useCase.enviarNotificacion(null)).hasMessage("El mensaje es obligatorio");
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, null, "3001234567", null, CanalNotificacion.SMS)))
                .hasMessage("El mensaje es obligatorio");
    }

    @Test
    void smsSinTelefonoSeRechaza() {
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, null, null, "Hola", CanalNotificacion.SMS)))
                .hasMessage("El telefono es obligatorio para enviar SMS");
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, null, "  ", "Hola", CanalNotificacion.SMS)))
                .hasMessage("El telefono es obligatorio para enviar SMS");
    }

    @Test
    void smsConIndicativoLoRespeta() {
        useCase.enviarNotificacion(new Notificacion(null, null, "+15551234567", "Hola", CanalNotificacion.SMS));

        verify(smsGateway).enviarSms("+15551234567", "Hola");
    }

    @Test
    void emailSinTipoUsaAsuntoPorDefecto() {
        useCase.enviarNotificacion(new Notificacion(null, "ana@t.co", null, "Hola", CanalNotificacion.EMAIL));
        useCase.enviarNotificacion(new Notificacion(" ", "ana@t.co", null, "Chao", CanalNotificacion.EMAIL));

        verify(emailGateway).enviarEmail("ana@t.co", "E-commerce", "Hola");
        verify(emailGateway).enviarEmail("ana@t.co", "E-commerce", "Chao");
    }

    @Test
    void emailEnBlancoSeRechaza() {
        assertThatThrownBy(() -> useCase.enviarNotificacion(new Notificacion(null, " ", null, "Hola", CanalNotificacion.EMAIL)))
                .hasMessage("El correo es obligatorio para enviar EMAIL");
    }
}
