package org.elis.restaurant.mapper;

import org.elis.restaurant.dto.UserResponse;
import org.elis.restaurant.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}
