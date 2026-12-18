package org.elis.restaurant.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.elis.restaurant.dto.AvailabilityResponse;
import org.elis.restaurant.dto.TableRequest;
import org.elis.restaurant.dto.TableResponse;
import org.elis.restaurant.entity.TimeSlot;
import org.elis.restaurant.facade.TableFacade;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tables")
@RequiredArgsConstructor
public class TableController {

    private final TableFacade tableFacade;

    /** Pubblico: disponibilità per data e fascia, es. ?date=2026-12-24&timeSlot=DINNER */
    @GetMapping("/availability")
    public AvailabilityResponse availability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam TimeSlot timeSlot) {
        return tableFacade.getAvailability(date, timeSlot);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public List<TableResponse> findAll() {
        return tableFacade.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public TableResponse findById(@PathVariable Long id) {
        return tableFacade.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TableResponse> create(@Valid @RequestBody TableRequest request) {
        TableResponse created = tableFacade.create(request);
        return ResponseEntity.created(URI.create("/api/tables/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TableResponse update(@PathVariable Long id, @Valid @RequestBody TableRequest request) {
        return tableFacade.update(id, request);
    }

    /**
     * 204 se il tavolo è stato eliminato; 200 con il tavolo disattivato
     * se aveva prenotazioni collegate (non si perde lo storico).
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TableResponse> delete(@PathVariable Long id) {
        boolean deleted = tableFacade.delete(id);
        return deleted
                ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(tableFacade.findById(id));
    }
}
