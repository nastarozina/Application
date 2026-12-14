package ru.rozhi.controller.dto;

public record CredentialRepresentation(
        String type,
        String value,
        Boolean temporary
) {}
