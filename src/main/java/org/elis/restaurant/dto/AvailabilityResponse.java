package org.elis.restaurant.dto;

import java.time.LocalDate;
import java.util.List;

import org.elis.restaurant.entity.TimeSlot;

/**
 * Disponibilità pubblica per data e fascia.
 *
 * @param totalSeats        capienza totale dei tavoli attivi
 * @param remainingSeats    coperti residui (posti dei tavoli ancora liberi)
 * @param bookedGuests      ospiti già prenotati (CONFIRMED + SEATED)
 * @param maxPartySize      gruppo più numeroso ancora accoglibile (posti del tavolo libero più grande)
 * @param freeTables        tavoli ancora liberi, dal più piccolo al più grande
 */
public record AvailabilityResponse(
        LocalDate date,
        TimeSlot timeSlot,
        long totalSeats,
        long remainingSeats,
        long bookedGuests,
        int maxPartySize,
        boolean available,
        List<TableResponse> freeTables
) {
}
