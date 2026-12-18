package org.elis.restaurant.mapper;

import java.util.List;

import org.elis.restaurant.dto.ReservationResponse;
import org.elis.restaurant.entity.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "tableNumber", source = "table.tableNumber")
    @Mapping(target = "tableSeats", source = "table.seats")
    ReservationResponse toResponse(Reservation reservation);

    List<ReservationResponse> toResponseList(List<Reservation> reservations);
}
