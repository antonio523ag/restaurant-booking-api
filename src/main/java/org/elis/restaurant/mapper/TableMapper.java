package org.elis.restaurant.mapper;

import java.util.List;

import org.elis.restaurant.dto.TableRequest;
import org.elis.restaurant.dto.TableResponse;
import org.elis.restaurant.entity.RestaurantTable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TableMapper {

    TableResponse toResponse(RestaurantTable table);

    List<TableResponse> toResponseList(List<RestaurantTable> tables);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", expression = "java(request.active() == null || request.active())")
    RestaurantTable toEntity(TableRequest request);
}
