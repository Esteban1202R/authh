package com.ecommerce.notificacion.infraestructure.driver_adapters.notificacion_sms;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// de la respuesta de twilio solo se usan estos campos
@NoArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class TwilioResponse {

    private String sid;
    private String status;

    @JsonProperty("error_message")
    private String errorMessage;
}
