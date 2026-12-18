package org.elis.restaurant.exception;

/**
 * Email già registrata (HTTP 409).
 */
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException(String message) {
        super(message);
    }
}
