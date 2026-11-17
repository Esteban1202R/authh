package com.ecommerce.notificacion.infraestructure.mapper;

import com.ecommerce.notificacion.domain.exception.ValidacionNegocioException;
import com.ecommerce.notificacion.domain.model.CanalNotificacion;
import com.ecommerce.notificacion.domain.model.Notificacion;
import com.ecommerce.notificacion.infraestructure.entry_points.dto.NotificacionRequest;
import org.springframework.stereotype.Component;

@Component
public class MapperNotificacion {

    // del json al dominio
    public Notificacion toNotificacion(NotificacionRequest peticion) {
        return new Notificacion(
                peticion.getTipo(),
                peticion.getEmail(),
                peticion.getTelefono(),
                peticion.getMensaje(),
                toCanal(peticion.getCanal())
        );
    }

    private CanalNotificacion toCanal(String canal) {
        try {
            return CanalNotificacion.valueOf(canal.trim().toUpperCase());
        } catch (Exception error) {
            throw new ValidacionNegocioException("Canal de notificacion invalido");
        }
    }
}
