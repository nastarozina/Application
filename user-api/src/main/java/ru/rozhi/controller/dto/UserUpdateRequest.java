package ru.rozhi.controller.dto;

public record UserUpdateRequest (
    String email,
    String firstName,
    String lastName
) {}
