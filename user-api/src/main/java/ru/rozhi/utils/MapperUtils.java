package ru.rozhi.utils;

import ru.rozhi.service.dto.KeycloakUserResponse;
import ru.rozhi.controller.dto.UserResponse;

public class MapperUtils {
    public static UserResponse getUserResponse(KeycloakUserResponse user) {
        return new UserResponse(
                user.id(),
                user.email(),
                user.firstName(),
                user.lastName()
        );
    }
}