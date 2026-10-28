package com.rutaexpress.rabbitadmin.dto;

public final class Names {

    private Names() {
    }

    public static final String REGEX = "^[A-Za-z0-9._-]{1,200}$";
    public static final String MESSAGE = "solo letras, dígitos, punto, guion y guion bajo (máx. 200)";
}
