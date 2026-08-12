package com.tecsup.app.micro.order.domain.exception;

/**
 * Excepción cuando el usuario referenciado por la orden no existe en el User Service
 */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(Long userId) {
        super("User not found with id: " + userId);
    }
}
