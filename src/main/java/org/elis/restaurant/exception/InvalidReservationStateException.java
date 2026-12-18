package org.elis.restaurant.exception;

/**
 * Transizione di stato non consentita, es. COMPLETED -> SEATED (HTTP 409).
 */
public class InvalidReservationStateException extends RuntimeException {

    public InvalidReservationStateException(String message) {
        super(message);
    }
}
