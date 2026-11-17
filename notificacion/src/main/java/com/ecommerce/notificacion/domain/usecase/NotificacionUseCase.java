package com.ecommerce.notificacion.domain.usecase;

import com.ecommerce.notificacion.domain.exception.ValidacionNegocioException;
import com.ecommerce.notificacion.domain.model.CanalNotificacion;
import com.ecommerce.notificacion.domain.model.Notificacion;
import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;
import com.ecommerce.notificacion.domain.model.gateway.EmailGateway;
import com.ecommerce.notificacion.domain.model.gateway.SmsGateway;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificacionUseCase {

    private static final String INDICATIVO_COLOMBIA = "+57";
    private static final String ASUNTO_POR_DEFECTO = "E-commerce";

    private final SmsGateway smsGateway;
    private final EmailGateway emailGateway;

    // un solo metodo para todos los canales, el canal decide el camino
    public ResultadoNotificacion enviarNotificacion(Notificacion notificacion) {

        if (notificacion == null || notificacion.getMensaje() == null || notificacion.getMensaje().isBlank()) {
            throw new ValidacionNegocioException("El mensaje es obligatorio");
        }

        if (notificacion.getCanal() == CanalNotificacion.SMS) {
            String telefono = normalizarTelefono(notificacion.getTelefono());
            return smsGateway.enviarSms(telefono, notificacion.getMensaje());
        }

        if (notificacion.getCanal() == CanalNotificacion.EMAIL) {
            validarEmail(notificacion.getEmail());
            return emailGateway.enviarEmail(notificacion.getEmail().trim(), armarAsunto(notificacion.getTipo()),
                    notificacion.getMensaje());
        }

        throw new ValidacionNegocioException("Canal de notificacion invalido");
    }

    // quita espacios y agrega el indicativo si no viene
    private String normalizarTelefono(String telefono) {
        if (telefono == null || telefono.isBlank()) {
            throw new ValidacionNegocioException("El telefono es obligatorio para enviar SMS");
        }

        String limpio = telefono.replaceAll("\\s+", "");

        if (!limpio.matches("^\\+?\\d{7,15}$")) {
            throw new ValidacionNegocioException("El telefono no tiene un formato valido");
        }

        if (limpio.startsWith("+")) {
            return limpio;
        }

        return INDICATIVO_COLOMBIA + limpio;
    }

    private void validarEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ValidacionNegocioException("El correo es obligatorio para enviar EMAIL");
        }

        if (!email.trim().matches("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$")) {
            throw new ValidacionNegocioException("El correo no tiene un formato valido");
        }
    }

    private String armarAsunto(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return ASUNTO_POR_DEFECTO;
        }
        return ASUNTO_POR_DEFECTO + " - " + tipo;
    }
}
