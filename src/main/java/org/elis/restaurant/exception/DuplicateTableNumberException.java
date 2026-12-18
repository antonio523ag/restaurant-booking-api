package org.elis.restaurant.exception;

/**
 * Numero di tavolo già esistente (HTTP 409).
 */
public class DuplicateTableNumberException extends RuntimeException {

    public DuplicateTableNumberException(String message) {
        super(message);
    }
}
