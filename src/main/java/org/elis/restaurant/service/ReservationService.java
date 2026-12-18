package org.elis.restaurant.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import lombok.RequiredArgsConstructor;
import org.elis.restaurant.entity.Reservation;
import org.elis.restaurant.entity.ReservationStatus;
import org.elis.restaurant.entity.RestaurantTable;
import org.elis.restaurant.entity.TimeSlot;
import org.elis.restaurant.entity.User;
import org.elis.restaurant.exception.CapacityExceededException;
import org.elis.restaurant.exception.DuplicateReservationException;
import org.elis.restaurant.exception.InvalidReservationDateException;
import org.elis.restaurant.exception.InvalidReservationStateException;
import org.elis.restaurant.exception.ReservationNotFoundException;
import org.elis.restaurant.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final TableService tableService;
    private final NotificationService notificationService;
    private final Clock clock;

    /**
     * Crea una prenotazione applicando, nell'ordine, le regole di business:
     * <ol>
     *   <li>data non nel passato → altrimenti {@link InvalidReservationDateException}</li>
     *   <li>nessuna prenotazione CONFIRMED dello stesso utente/email per data e fascia
     *       → altrimenti {@link DuplicateReservationException}</li>
     *   <li>assegnazione del tavolo libero più piccolo con seats >= guests
     *       → altrimenti {@link CapacityExceededException} (nessuna notifica inviata)</li>
     *   <li>salvataggio con stato CONFIRMED e invio della conferma</li>
     * </ol>
     */
    public Reservation createReservation(User user, String customerName, String customerEmail,
                                         LocalDate date, TimeSlot timeSlot, int guests) {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(customerName, "customerName");
        Objects.requireNonNull(customerEmail, "customerEmail");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(timeSlot, "timeSlot");
        if (guests < 1) {
            throw new IllegalArgumentException("Il numero di ospiti deve essere almeno 1");
        }

        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new InvalidReservationDateException(
                    "Impossibile prenotare per il " + date + ": la data è nel passato");
        }

        String email = customerEmail.trim().toLowerCase();
        if (reservationRepository.existsDuplicate(user.getId(), email, date, timeSlot, ReservationStatus.CONFIRMED)) {
            throw new DuplicateReservationException(
                    "Esiste già una prenotazione confermata per " + date + " (" + timeSlot + ")");
        }

        RestaurantTable table = tableService.findSmallestAvailableTable(date, timeSlot, guests)
                .orElseThrow(() -> new CapacityExceededException(
                        "Nessun tavolo disponibile per " + guests + " persone il " + date + " (" + timeSlot + ")"));

        Reservation reservation = Reservation.builder()
                .user(user)
                .table(table)
                .customerName(customerName.trim())
                .customerEmail(email)
                .reservationDate(date)
                .timeSlot(timeSlot)
                .guests(guests)
                .status(ReservationStatus.CONFIRMED)
                .build();

        Reservation saved = reservationRepository.save(reservation);
        notificationService.sendConfirmation(saved);
        return saved;
    }

    // ---------- Letture ----------

    @Transactional(readOnly = true)
    public Reservation getById(Long id) {
        return reservationRepository.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Reservation> findAll() {
        return reservationRepository.findAllByOrderByReservationDateAscTimeSlotAscIdAsc();
    }

    @Transactional(readOnly = true)
    public List<Reservation> findByUser(Long userId) {
        return reservationRepository.findByUserIdOrderByReservationDateAscTimeSlotAsc(userId);
    }

    /** Prenotazioni di una data; se {@code date} è null usa la data odierna. */
    @Transactional(readOnly = true)
    public List<Reservation> findByDate(LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now(clock);
        return reservationRepository.findByReservationDateOrderByTimeSlotAscIdAsc(target);
    }

    @Transactional(readOnly = true)
    public long countBookedGuests(LocalDate date, TimeSlot timeSlot) {
        Long booked = reservationRepository.sumBookedGuests(date, timeSlot, ReservationStatus.OCCUPYING);
        return booked == null ? 0 : booked;
    }

    // ---------- Transizioni di stato ----------

    /** CONFIRMED -> SEATED (arrivo del cliente). */
    public Reservation markAsSeated(Long id) {
        return transition(id, ReservationStatus.CONFIRMED, ReservationStatus.SEATED);
    }

    /** SEATED -> COMPLETED (tavolo liberato). */
    public Reservation markAsCompleted(Long id) {
        return transition(id, ReservationStatus.SEATED, ReservationStatus.COMPLETED);
    }

    /** CONFIRMED -> CANCELLED, con notifica al cliente. */
    public Reservation cancel(Long id) {
        Reservation cancelled = transition(id, ReservationStatus.CONFIRMED, ReservationStatus.CANCELLED);
        notificationService.sendCancellation(cancelled);
        return cancelled;
    }

    private Reservation transition(Long id, ReservationStatus expected, ReservationStatus target) {
        Reservation reservation = getById(id);
        if (reservation.getStatus() != expected) {
            throw new InvalidReservationStateException(
                    "Impossibile passare da " + reservation.getStatus() + " a " + target
                            + ": lo stato richiesto è " + expected);
        }
        reservation.setStatus(target);
        return reservationRepository.save(reservation);
    }
}
