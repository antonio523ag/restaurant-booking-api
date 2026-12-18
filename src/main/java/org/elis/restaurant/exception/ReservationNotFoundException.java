package org.elis.restaurant.exception;

/**
 * Prenotazione inesistente (HTTP 404).
 */
public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(Long id) {
        super("Prenotazione con id " + id + " non trovata");
    }
}
