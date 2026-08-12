package com.tecsup.app.micro.order.domain.exception;

/**
 * Excepción cuando los datos de la orden son inválidos
 */
public class InvalidOrderDataException extends RuntimeException {

    public InvalidOrderDataException(String message) {
        super(message);
    }
}
