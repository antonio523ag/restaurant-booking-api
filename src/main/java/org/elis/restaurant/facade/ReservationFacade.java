package org.elis.restaurant.facade;

import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.elis.restaurant.dto.ReservationRequest;
import org.elis.restaurant.dto.ReservationResponse;
import org.elis.restaurant.entity.Reservation;
import org.elis.restaurant.entity.Role;
import org.elis.restaurant.entity.User;
import org.elis.restaurant.mapper.ReservationMapper;
import org.elis.restaurant.security.AuthenticatedUser;
import org.elis.restaurant.service.ReservationService;
import org.elis.restaurant.service.UserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordina UserService e ReservationService, applica i controlli di "proprietà"
 * (un CUSTOMER vede/cancella solo le proprie prenotazioni) e mappa le entità in DTO.
 * La transazione resta aperta fino al mapping, così le relazioni LAZY sono leggibili.
 */
@Component
@RequiredArgsConstructor
@Transactional
public class ReservationFacade {

    private final ReservationService reservationService;
    private final UserService userService;
    private final ReservationMapper reservationMapper;

    public ReservationResponse create(ReservationRequest request, AuthenticatedUser currentUser) {
        User user = userService.getById(currentUser.id());
        Reservation reservation = reservationService.createReservation(
                user,
                request.customerName(),
                request.customerEmail(),
                request.reservationDate(),
                request.timeSlot(),
                request.guests());
        return reservationMapper.toResponse(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> findMine(AuthenticatedUser currentUser) {
        return reservationMapper.toResponseList(reservationService.findByUser(currentUser.id()));
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> findAll(LocalDate date) {
        List<Reservation> reservations = date == null
                ? reservationService.findAll()
                : reservationService.findByDate(date);
        return reservationMapper.toResponseList(reservations);
    }

    /** Prenotazioni del giorno (default: oggi) per lo STAFF. */
    @Transactional(readOnly = true)
    public List<ReservationResponse> findDaily(LocalDate date) {
        return reservationMapper.toResponseList(reservationService.findByDate(date));
    }

    @Transactional(readOnly = true)
    public ReservationResponse findById(Long id, AuthenticatedUser currentUser) {
        Reservation reservation = reservationService.getById(id);
        checkOwnershipIfCustomer(reservation, currentUser);
        return reservationMapper.toResponse(reservation);
    }

    public ReservationResponse cancel(Long id, AuthenticatedUser currentUser) {
        Reservation reservation = reservationService.getById(id);
        checkOwnershipIfCustomer(reservation, currentUser);
        return reservationMapper.toResponse(reservationService.cancel(id));
    }

    public ReservationResponse markAsSeated(Long id) {
        return reservationMapper.toResponse(reservationService.markAsSeated(id));
    }

    public ReservationResponse markAsCompleted(Long id) {
        return reservationMapper.toResponse(reservationService.markAsCompleted(id));
    }

    private void checkOwnershipIfCustomer(Reservation reservation, AuthenticatedUser currentUser) {
        if (currentUser.hasRole(Role.CUSTOMER)
                && !reservation.getUser().getId().equals(currentUser.id())) {
            throw new AccessDeniedException("La prenotazione " + reservation.getId() + " non ti appartiene");
        }
    }
}
