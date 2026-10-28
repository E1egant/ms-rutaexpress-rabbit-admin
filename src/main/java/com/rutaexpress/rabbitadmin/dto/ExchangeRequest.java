package com.rutaexpress.rabbitadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ExchangeRequest(
        @NotBlank(message = "name es obligatorio")
        @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String name,
        @NotBlank(message = "type es obligatorio")
        @Pattern(regexp = "^(direct|topic|fanout)$", message = "type debe ser direct, topic o fanout") String type,
        Boolean durable) {

    public boolean isDurable() {
        return durable == null || durable;
    }
}
