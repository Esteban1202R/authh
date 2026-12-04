package com.ecommerce.authh.infraestructure.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

// reglas de @PreAuthorize: el jwt trae el id del usuario en sub y el rol en las autoridades
@Component("permisos")
public class Permisos {

    public boolean esDuenoOAdmin(Authentication auth, Long id) {
        if (auth == null) {
            return false;
        }
        if (tieneRol(auth, "ROLE_ADMIN")) {
            return true;
        }
        return id != null && tieneRol(auth, "ROLE_USER") && auth.getName().equals(String.valueOf(id));
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(rol));
    }
}
