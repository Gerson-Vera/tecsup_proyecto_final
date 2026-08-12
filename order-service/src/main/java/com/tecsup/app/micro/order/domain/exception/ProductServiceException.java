package com.tecsup.app.micro.order.domain.exception;

/**
 * Excepción cuando hay error al comunicarse con el Product Service
 */
public class ProductServiceException extends RuntimeException {

    public ProductServiceException(String message) {
        super(message);
    }

    public ProductServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
