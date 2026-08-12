package com.tecsup.app.micro.user.domain.exception;

/**
 * Excepción cuando el email o la contraseña no son correctos
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
