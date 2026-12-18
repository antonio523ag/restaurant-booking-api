package org.elis.restaurant.service;

import org.elis.restaurant.entity.Reservation;

/**
 * Invio notifiche al cliente. L'implementazione di default ({@link LoggingNotificationService})
 * è uno stub che scrive sul log: in produzione si sostituirebbe con un invio email reale.
 */
public interface NotificationService {

    void sendConfirmation(Reservation reservation);

    void sendCancellation(Reservation reservation);
}
