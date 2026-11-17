package com.ecommerce.authh.infraestructure.driver_adapters;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Entity
@Table(name = "usuarios")

public class UsuarioData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    @Column(length = 40, nullable = false, unique = true)
    private String correo;
    private String clave;
    private String rol;
    private String numerodecelular;
    private Integer edad;
    // numeric(15,2): el dinero no se guarda en double para no perder centavos
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal saldo;

}
