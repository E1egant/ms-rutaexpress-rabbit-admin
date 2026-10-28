package com.rutaexpress.rabbitadmin.dto;

public record QueueInfoResponse(String name, int messages, int consumers) {
}
