package com.ecommerce.notificacion.infraestructure.entry_points;

import com.ecommerce.notificacion.domain.exception.ValidacionNegocioException;
import com.ecommerce.notificacion.domain.model.ResultadoNotificacion;
import com.ecommerce.notificacion.domain.usecase.NotificacionUseCase;
import com.ecommerce.notificacion.infraestructure.entry_points.dto.NotificacionRequest;
import com.ecommerce.notificacion.infraestructure.mapper.MapperNotificacion;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ecommerce/notificacion")
@RequiredArgsConstructor
public class NotificacionController {

    private final NotificacionUseCase notificacionUseCase;
    private final MapperNotificacion mapperNotificacion;

    @PostMapping("/enviar")
    public ResponseEntity<?> enviarNotificacion(@RequestBody NotificacionRequest peticion){
        try{
            ResultadoNotificacion resultado = notificacionUseCase.enviarNotificacion(mapperNotificacion.toNotificacion(peticion));
            return new ResponseEntity<>(resultado, HttpStatus.OK);
        } catch (ValidacionNegocioException reglaDeNegocio){
            return new ResponseEntity<>(reglaDeNegocio.getMessage(), HttpStatus.OK);
        }
    }
}
