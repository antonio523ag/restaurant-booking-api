package org.elis.restaurant.dto;

public record TableResponse(
        Long id,
        Integer tableNumber,
        Integer seats,
        boolean active
) {
}
