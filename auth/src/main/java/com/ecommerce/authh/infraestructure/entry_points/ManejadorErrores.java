package com.ecommerce.authh.infraestructure.entry_points;

import com.ecommerce.authh.domain.exception.NoEncontradoException;
import com.ecommerce.authh.domain.exception.ValidacionNegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// un solo lugar para los codigos de error; el cuerpo siempre es {"error": "..."}
@RestControllerAdvice
public class ManejadorErrores {

    private static final String CORREO_REPETIDO = "El correo ya esta registrado";

    @ExceptionHandler(ValidacionNegocioException.class)
    public ResponseEntity<Map<String, String>> reglaDeNegocio(ValidacionNegocioException error) {
        HttpStatus codigo = CORREO_REPETIDO.equals(error.getMessage()) ? HttpStatus.CONFLICT : HttpStatus.BAD_REQUEST;
        return new ResponseEntity<>(Map.of("error", error.getMessage()), codigo);
    }

    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<Map<String, String>> noEncontrado(NoEncontradoException error) {
        return new ResponseEntity<>(Map.of("error", error.getMessage()), HttpStatus.NOT_FOUND);
    }
}
