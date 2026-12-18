package org.elis.restaurant.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.elis.restaurant.entity.ReservationStatus;
import org.elis.restaurant.entity.RestaurantTable;
import org.elis.restaurant.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

    // ---------- Query derivate ----------

    Optional<RestaurantTable> findByTableNumber(Integer tableNumber);

    boolean existsByTableNumber(Integer tableNumber);

    List<RestaurantTable> findAllByOrderByTableNumberAsc();

    List<RestaurantTable> findByActiveTrueOrderByTableNumberAsc();

    List<RestaurantTable> findByActiveTrueAndSeatsGreaterThanEqualOrderBySeatsAsc(Integer minSeats);

    // ---------- Query JPQL ----------

    /**
     * Tavoli attivi con almeno {@code minSeats} posti NON occupati da prenotazioni
     * negli stati indicati (es. CONFIRMED, SEATED) per data e fascia.
     * Ordinati dal più piccolo al più grande: il primo elemento è il tavolo "ottimale".
     */
    @Query("""
            SELECT t FROM RestaurantTable t
            WHERE t.active = true
              AND t.seats >= :minSeats
              AND t.id NOT IN (
                    SELECT r.table.id FROM Reservation r
                    WHERE r.reservationDate = :date
                      AND r.timeSlot = :timeSlot
                      AND r.status IN :statuses)
            ORDER BY t.seats ASC, t.tableNumber ASC
            """)
    List<RestaurantTable> findFreeTablesWithMinSeats(@Param("date") LocalDate date,
                                                     @Param("timeSlot") TimeSlot timeSlot,
                                                     @Param("minSeats") int minSeats,
                                                     @Param("statuses") Collection<ReservationStatus> statuses);

    /**
     * Coperti residui per data e fascia: somma dei posti dei tavoli attivi
     * non ancora assegnati a una prenotazione negli stati indicati.
     */
    @Query("""
            SELECT COALESCE(SUM(t.seats), 0) FROM RestaurantTable t
            WHERE t.active = true
              AND t.id NOT IN (
                    SELECT r.table.id FROM Reservation r
                    WHERE r.reservationDate = :date
                      AND r.timeSlot = :timeSlot
                      AND r.status IN :statuses)
            """)
    Long calculateRemainingSeats(@Param("date") LocalDate date,
                                 @Param("timeSlot") TimeSlot timeSlot,
                                 @Param("statuses") Collection<ReservationStatus> statuses);

    /** Capienza totale della sala (solo tavoli attivi). */
    @Query("SELECT COALESCE(SUM(t.seats), 0) FROM RestaurantTable t WHERE t.active = true")
    Long sumActiveSeats();
}
