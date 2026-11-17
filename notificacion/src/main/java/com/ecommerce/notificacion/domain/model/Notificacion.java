package com.ecommerce.notificacion.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// lo que se quiere notificar
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Notificacion {

    private String tipo;
    private String email;
    private String telefono;
    private String mensaje;
    private CanalNotificacion canal;
}
