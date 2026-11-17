package com.ecommerce.notificacion.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// lo que responde el proveedor. idProveedor sirve para la trazabilidad
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class ResultadoNotificacion {

    private String estado;
    private CanalNotificacion canal;
    private String idProveedor;
    private String detalle;
}
