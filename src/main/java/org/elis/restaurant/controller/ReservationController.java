package org.elis.restaurant.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.elis.restaurant.dto.ReservationRequest;
import org.elis.restaurant.dto.ReservationResponse;
import org.elis.restaurant.facade.ReservationFacade;
import org.elis.restaurant.security.AuthenticatedUser;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationFacade reservationFacade;

    // ---------- CUSTOMER ----------

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request,
                                                      @AuthenticationPrincipal AuthenticatedUser currentUser) {
        ReservationResponse created = reservationFacade.create(request, currentUser);
        return ResponseEntity.created(URI.create("/api/reservations/" + created.id())).body(created);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<ReservationResponse> findMine(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return reservationFacade.findMine(currentUser);
    }

    // ---------- ADMIN ----------

    /** Tutte le prenotazioni, opzionalmente filtrate per data (?date=yyyy-MM-dd). */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReservationResponse> findAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reservationFacade.findAll(date);
    }

    // ---------- STAFF ----------

    /** Prenotazioni del giorno (default oggi). */
    @GetMapping("/daily")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public List<ReservationResponse> findDaily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reservationFacade.findDaily(date);
    }

    @PatchMapping("/{id}/seat")
    @PreAuthorize("hasRole('STAFF')")
    public ReservationResponse markAsSeated(@PathVariable Long id) {
        return reservationFacade.markAsSeated(id);
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('STAFF')")
    public ReservationResponse markAsCompleted(@PathVariable Long id) {
        return reservationFacade.markAsCompleted(id);
    }

    // ---------- Condivisi (con controllo di proprietà per CUSTOMER) ----------

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'CUSTOMER')")
    public ReservationResponse findById(@PathVariable Long id,
                                        @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return reservationFacade.findById(id, currentUser);
    }

    /** Cancellazione logica: lo stato diventa CANCELLED. ADMIN qualsiasi, CUSTOMER solo le proprie. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public ReservationResponse cancel(@PathVariable Long id,
                                      @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return reservationFacade.cancel(id, currentUser);
    }
}
