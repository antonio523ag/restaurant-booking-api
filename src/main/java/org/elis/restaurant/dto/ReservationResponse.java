package org.elis.restaurant.dto;

import java.time.LocalDate;

import org.elis.restaurant.entity.ReservationStatus;
import org.elis.restaurant.entity.TimeSlot;

public record ReservationResponse(
        Long id,
        Long userId,
        Integer tableNumber,
        Integer tableSeats,
        String customerName,
        String customerEmail,
        LocalDate reservationDate,
        TimeSlot timeSlot,
        Integer guests,
        ReservationStatus status
) {
}
