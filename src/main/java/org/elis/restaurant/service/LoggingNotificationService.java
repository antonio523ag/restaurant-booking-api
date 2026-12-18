package org.elis.restaurant.service;

import lombok.extern.slf4j.Slf4j;
import org.elis.restaurant.entity.Reservation;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class LoggingNotificationService implements NotificationService {

    @Override
    public void sendConfirmation(Reservation reservation) {
        log.info("[EMAIL SIMULATA] A: {} | Oggetto: Prenotazione #{} confermata | "
                        + "{} - {} - {} ospiti - tavolo n. {}",
                reservation.getCustomerEmail(), reservation.getId(), reservation.getReservationDate(),
                reservation.getTimeSlot(), reservation.getGuests(), reservation.getTable().getTableNumber());
    }

    @Override
    public void sendCancellation(Reservation reservation) {
        log.info("[EMAIL SIMULATA] A: {} | Oggetto: Prenotazione #{} cancellata | {} - {}",
                reservation.getCustomerEmail(), reservation.getId(), reservation.getReservationDate(),
                reservation.getTimeSlot());
    }
}
