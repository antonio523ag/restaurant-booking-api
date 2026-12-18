package org.elis.restaurant.exception;

/**
 * Tavolo inesistente (HTTP 404).
 */
public class TableNotFoundException extends RuntimeException {

    public TableNotFoundException(Long id) {
        super("Tavolo con id " + id + " non trovato");
    }
}
