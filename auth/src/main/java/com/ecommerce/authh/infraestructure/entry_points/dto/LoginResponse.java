package com.ecommerce.authh.infraestructure.entry_points.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

// lo que devuelve el login: el token que hay que mandar en Authorization: Bearer
@Getter
@AllArgsConstructor
public class LoginResponse {

    private String token;
    private String tipo;
    private long expiraEnSegundos;
}
