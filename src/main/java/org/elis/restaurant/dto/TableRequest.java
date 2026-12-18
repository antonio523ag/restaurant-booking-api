package org.elis.restaurant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Creazione/aggiornamento tavolo (solo ADMIN). Se {@code active} è null vale true. */
public record TableRequest(
        @NotNull(message = "Il numero del tavolo è obbligatorio")
        @Min(value = 1, message = "Il numero del tavolo deve essere >= 1")
        Integer tableNumber,

        @NotNull(message = "Il numero di posti è obbligatorio")
        @Min(value = 1, message = "Un tavolo deve avere almeno 1 posto")
        @Max(value = 20, message = "Un tavolo può avere al massimo 20 posti")
        Integer seats,

        Boolean active
) {
}
