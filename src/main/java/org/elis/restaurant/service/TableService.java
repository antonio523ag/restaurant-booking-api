package org.elis.restaurant.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.elis.restaurant.entity.ReservationStatus;
import org.elis.restaurant.entity.RestaurantTable;
import org.elis.restaurant.entity.TimeSlot;
import org.elis.restaurant.exception.DuplicateTableNumberException;
import org.elis.restaurant.exception.TableNotFoundException;
import org.elis.restaurant.repository.ReservationRepository;
import org.elis.restaurant.repository.RestaurantTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TableService {

    private final RestaurantTableRepository tableRepository;
    private final ReservationRepository reservationRepository;

    // ---------- CRUD ----------

    @Transactional(readOnly = true)
    public List<RestaurantTable> findAll() {
        return tableRepository.findAllByOrderByTableNumberAsc();
    }

    @Transactional(readOnly = true)
    public RestaurantTable findById(Long id) {
        return tableRepository.findById(id).orElseThrow(() -> new TableNotFoundException(id));
    }

    public RestaurantTable create(RestaurantTable table) {
        Objects.requireNonNull(table, "table");
        validateSeats(table.getSeats());
        if (tableRepository.existsByTableNumber(table.getTableNumber())) {
            throw new DuplicateTableNumberException(
                    "Esiste già un tavolo con numero " + table.getTableNumber());
        }
        table.setId(null);
        return tableRepository.save(table);
    }

    public RestaurantTable update(Long id, RestaurantTable changes) {
        Objects.requireNonNull(changes, "changes");
        validateSeats(changes.getSeats());
        RestaurantTable existing = findById(id);

        boolean numberChanged = !existing.getTableNumber().equals(changes.getTableNumber());
        if (numberChanged && tableRepository.existsByTableNumber(changes.getTableNumber())) {
            throw new DuplicateTableNumberException(
                    "Esiste già un tavolo con numero " + changes.getTableNumber());
        }

        existing.setTableNumber(changes.getTableNumber());
        existing.setSeats(changes.getSeats());
        existing.setActive(changes.isActive());
        return tableRepository.save(existing);
    }

    /**
     * Elimina il tavolo. Se ha prenotazioni collegate (storico) non può essere rimosso fisicamente:
     * viene disattivato e non sarà più assegnato.
     *
     * @return true se eliminato fisicamente, false se solo disattivato
     */
    public boolean delete(Long id) {
        RestaurantTable table = findById(id);
        if (reservationRepository.existsByTableId(id)) {
            table.setActive(false);
            tableRepository.save(table);
            return false;
        }
        tableRepository.delete(table);
        return true;
    }

    // ---------- Disponibilità ----------

    /**
     * Tavolo libero più piccolo con {@code seats >= guests} per data e fascia
     * (ottimizzazione della sala). Optional vuoto se non c'è disponibilità.
     */
    @Transactional(readOnly = true)
    public Optional<RestaurantTable> findSmallestAvailableTable(LocalDate date, TimeSlot timeSlot, int guests) {
        if (guests < 1) {
            throw new IllegalArgumentException("Il numero di ospiti deve essere almeno 1");
        }
        return tableRepository
                .findFreeTablesWithMinSeats(date, timeSlot, guests, ReservationStatus.OCCUPYING)
                .stream()
                .findFirst();
    }

    @Transactional(readOnly = true)
    public List<RestaurantTable> findFreeTables(LocalDate date, TimeSlot timeSlot) {
        return tableRepository.findFreeTablesWithMinSeats(date, timeSlot, 1, ReservationStatus.OCCUPYING);
    }

    @Transactional(readOnly = true)
    public long calculateRemainingSeats(LocalDate date, TimeSlot timeSlot) {
        Long remaining = tableRepository.calculateRemainingSeats(date, timeSlot, ReservationStatus.OCCUPYING);
        return remaining == null ? 0 : remaining;
    }

    @Transactional(readOnly = true)
    public long calculateTotalSeats() {
        Long total = tableRepository.sumActiveSeats();
        return total == null ? 0 : total;
    }

    private void validateSeats(Integer seats) {
        if (seats == null || seats < 1) {
            throw new IllegalArgumentException("Un tavolo deve avere almeno 1 posto");
        }
    }
}
