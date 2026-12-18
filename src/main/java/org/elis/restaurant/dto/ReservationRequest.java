package org.elis.restaurant.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.elis.restaurant.entity.TimeSlot;

public record ReservationRequest(
        @NotBlank(message = "Il nome del cliente è obbligatorio")
        @Size(max = 100, message = "Il nome può contenere al massimo 100 caratteri")
        String customerName,

        @NotBlank(message = "L'email del cliente è obbligatoria")
        @Email(message = "Formato email non valido")
        @Size(max = 150)
        String customerEmail,

        @NotNull(message = "La data è obbligatoria")
        @FutureOrPresent(message = "Non è possibile prenotare per una data passata")
        LocalDate reservationDate,

        @NotNull(message = "La fascia oraria è obbligatoria (LUNCH o DINNER)")
        TimeSlot timeSlot,

        @NotNull(message = "Il numero di ospiti è obbligatorio")
        @Min(value = 1, message = "Serve almeno 1 ospite")
        @Max(value = 12, message = "Per gruppi oltre 12 persone contattare il ristorante")
        Integer guests
) {
}
