package com.tecsup.app.micro.order.domain.exception;

/**
 * Excepción cuando un producto referenciado por la orden no existe en el Product Service
 */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(Long productId) {
        super("Product not found with id: " + productId);
    }
}
