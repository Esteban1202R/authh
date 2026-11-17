package com.ecommerce.notificacion.infraestructure.entry_points.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// lo que llega en el json. canal: SMS (usa telefono) o EMAIL (usa email)
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class NotificacionRequest {

    private String tipo;
    private String email;
    private String telefono;
    private String mensaje;
    private String canal;
}
