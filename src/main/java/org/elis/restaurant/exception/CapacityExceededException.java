package org.elis.restaurant.exception;

/**
 * Nessun tavolo libero con capienza sufficiente per data e fascia richieste (HTTP 409).
 */
public class CapacityExceededException extends RuntimeException {

    public CapacityExceededException(String message) {
        super(message);
    }
}
