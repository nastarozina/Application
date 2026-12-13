package ru.rozhi.service.dto;

public record KeycloakUserResponse(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        Boolean enabled
) {}
