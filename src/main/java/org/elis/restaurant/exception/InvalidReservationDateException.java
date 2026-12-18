package org.elis.restaurant.exception;

/**
 * Data della prenotazione nel passato (HTTP 400).
 */
public class InvalidReservationDateException extends RuntimeException {

    public InvalidReservationDateException(String message) {
        super(message);
    }
}
