package org.elis.restaurant.facade;

import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.elis.restaurant.dto.AvailabilityResponse;
import org.elis.restaurant.dto.TableRequest;
import org.elis.restaurant.dto.TableResponse;
import org.elis.restaurant.entity.RestaurantTable;
import org.elis.restaurant.entity.TimeSlot;
import org.elis.restaurant.mapper.TableMapper;
import org.elis.restaurant.service.ReservationService;
import org.elis.restaurant.service.TableService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class TableFacade {

    private final TableService tableService;
    private final ReservationService reservationService;
    private final TableMapper tableMapper;

    @Transactional(readOnly = true)
    public List<TableResponse> findAll() {
        return tableMapper.toResponseList(tableService.findAll());
    }

    @Transactional(readOnly = true)
    public TableResponse findById(Long id) {
        return tableMapper.toResponse(tableService.findById(id));
    }

    public TableResponse create(TableRequest request) {
        RestaurantTable created = tableService.create(tableMapper.toEntity(request));
        return tableMapper.toResponse(created);
    }

    public TableResponse update(Long id, TableRequest request) {
        RestaurantTable updated = tableService.update(id, tableMapper.toEntity(request));
        return tableMapper.toResponse(updated);
    }

    /** @return true se eliminato fisicamente, false se disattivato perché con storico prenotazioni */
    public boolean delete(Long id) {
        return tableService.delete(id);
    }

    /** Verifica la disponibilità combinando dati di TableService e ReservationService. */
    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(LocalDate date, TimeSlot timeSlot) {
        List<RestaurantTable> freeTables = tableService.findFreeTables(date, timeSlot);
        long totalSeats = tableService.calculateTotalSeats();
        long remainingSeats = tableService.calculateRemainingSeats(date, timeSlot);
        long bookedGuests = reservationService.countBookedGuests(date, timeSlot);
        int maxPartySize = freeTables.stream().mapToInt(RestaurantTable::getSeats).max().orElse(0);

        return new AvailabilityResponse(date, timeSlot, totalSeats, remainingSeats, bookedGuests,
                maxPartySize, !freeTables.isEmpty(), tableMapper.toResponseList(freeTables));
    }
}
