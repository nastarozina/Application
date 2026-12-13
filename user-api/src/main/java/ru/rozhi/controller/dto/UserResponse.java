package ru.rozhi.controller.dto;

public record UserResponse(
        String id,
        String email,
        String firstName,
        String lastName
) {}