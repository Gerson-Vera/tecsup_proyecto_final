package com.tecsup.app.micro.order.domain.exception;

/**
 * Excepción cuando hay error al comunicarse con el User Service
 */
public class UserServiceException extends RuntimeException {

    public UserServiceException(String message) {
        super(message);
    }

    public UserServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
