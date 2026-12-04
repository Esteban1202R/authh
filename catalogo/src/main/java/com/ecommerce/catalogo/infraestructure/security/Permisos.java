package com.ecommerce.catalogo.infraestructure.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

// reglas de @PreAuthorize: el jwt de auth trae el id del usuario en sub y el rol en las autoridades
@Component("permisos")
public class Permisos {

    public boolean esDuenoOAdmin(Authentication auth, Long idUsuario) {
        if (auth == null) {
            return false;
        }
        if (tieneRol(auth, "ROLE_ADMIN")) {
            return true;
        }
        return idUsuario != null && tieneRol(auth, "ROLE_USER") && auth.getName().equals(String.valueOf(idUsuario));
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(rol));
    }
}
