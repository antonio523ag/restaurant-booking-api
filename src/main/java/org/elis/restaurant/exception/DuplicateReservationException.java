package org.elis.restaurant.exception;

/**
 * L'utente o l'email ha già una prenotazione CONFIRMED nella stessa data e fascia (HTTP 409).
 */
public class DuplicateReservationException extends RuntimeException {

    public DuplicateReservationException(String message) {
        super(message);
    }
}
