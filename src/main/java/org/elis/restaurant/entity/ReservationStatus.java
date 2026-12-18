package org.elis.restaurant.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo di vita: CONFIRMED -> SEATED -> COMPLETED, oppure CONFIRMED -> CANCELLED.
 */
public enum ReservationStatus {
    CONFIRMED,
    SEATED,
    COMPLETED,
    CANCELLED;

    /** Stati che tengono occupato un tavolo per data e fascia oraria. */
    public static final Set<ReservationStatus> OCCUPYING = EnumSet.of(CONFIRMED, SEATED);
}
