package com.ecommerce.authh.infraestructure.entry_points.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// lo que entra por el json, sin saldo ni rol para que no los puedan mandar
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioRequest {

    private Long id;
    private String nombre;
    private String correo;
    private String clave;
    private String numerodecelular;
    private Integer edad;
}
