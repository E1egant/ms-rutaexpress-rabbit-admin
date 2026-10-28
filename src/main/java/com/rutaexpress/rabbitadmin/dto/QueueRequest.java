package com.rutaexpress.rabbitadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** deadLetter=true crea también la DLQ "name.dlq" enlazada al exchange de mensajes muertos. */
public record QueueRequest(
        @NotBlank(message = "name es obligatorio")
        @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String name,
        Boolean durable,
        Boolean deadLetter) {

    public boolean isDurable() {
        return durable == null || durable;
    }

    public boolean hasDeadLetter() {
        return deadLetter != null && deadLetter;
    }
}
