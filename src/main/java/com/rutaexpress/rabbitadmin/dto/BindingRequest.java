package com.rutaexpress.rabbitadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BindingRequest(
        @NotBlank(message = "exchange es obligatorio")
        @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String exchange,
        @NotBlank(message = "queue es obligatorio")
        @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String queue,
        @Size(max = 255, message = "routingKey admite hasta 255 caracteres") String routingKey) {

    public String key() {
        return routingKey == null ? "" : routingKey;
    }
}
