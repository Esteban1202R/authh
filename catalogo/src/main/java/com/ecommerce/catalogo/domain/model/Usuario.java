package com.ecommerce.catalogo.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

// datos del usuario que trae auth
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Usuario {

    private Long id;
    private String nombre;
    private String correo;
    private String numerodecelular;
    private BigDecimal saldo;
}
