package org.elis.restaurant.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.elis.restaurant.entity.Reservation;
import org.elis.restaurant.entity.ReservationStatus;
import org.elis.restaurant.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // ---------- Query derivate ----------

    List<Reservation> findByUserIdOrderByReservationDateAscTimeSlotAsc(Long userId);

    List<Reservation> findByReservationDateOrderByTimeSlotAscIdAsc(LocalDate reservationDate);

    List<Reservation> findAllByOrderByReservationDateAscTimeSlotAscIdAsc();

    List<Reservation> findByReservationDateAndTimeSlotAndStatusIn(LocalDate reservationDate,
                                                                  TimeSlot timeSlot,
                                                                  Collection<ReservationStatus> statuses);

    boolean existsByTableId(Long tableId);

    long countByStatus(ReservationStatus status);

    // ---------- Query JPQL ----------

    /**
     * true se esiste già una prenotazione nello stato indicato per la stessa data e fascia
     * appartenente allo stesso utente OPPURE con la stessa email (case-insensitive).
     */
    @Query("""
            SELECT COUNT(r) > 0 FROM Reservation r
            WHERE r.reservationDate = :date
              AND r.timeSlot = :timeSlot
              AND r.status = :status
              AND (r.user.id = :userId OR LOWER(r.customerEmail) = LOWER(:email))
            """)
    boolean existsDuplicate(@Param("userId") Long userId,
                            @Param("email") String email,
                            @Param("date") LocalDate date,
                            @Param("timeSlot") TimeSlot timeSlot,
                            @Param("status") ReservationStatus status);

    /** Coperti (ospiti) già prenotati per data e fascia negli stati indicati. */
    @Query("""
            SELECT COALESCE(SUM(r.guests), 0) FROM Reservation r
            WHERE r.reservationDate = :date
              AND r.timeSlot = :timeSlot
              AND r.status IN :statuses
            """)
    Long sumBookedGuests(@Param("date") LocalDate date,
                         @Param("timeSlot") TimeSlot timeSlot,
                         @Param("statuses") Collection<ReservationStatus> statuses);

    /** true se il tavolo è già occupato per data e fascia negli stati indicati. */
    @Query("""
            SELECT COUNT(r) > 0 FROM Reservation r
            WHERE r.table.id = :tableId
              AND r.reservationDate = :date
              AND r.timeSlot = :timeSlot
              AND r.status IN :statuses
            """)
    boolean isTableBooked(@Param("tableId") Long tableId,
                          @Param("date") LocalDate date,
                          @Param("timeSlot") TimeSlot timeSlot,
                          @Param("statuses") Collection<ReservationStatus> statuses);
}
