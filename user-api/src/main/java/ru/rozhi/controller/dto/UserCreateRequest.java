package ru.rozhi.controller.dto;

import java.util.List;

public record UserCreateRequest (
    String username,
    String email,
    String firstName,
    String lastName,
    Boolean enabled,
    List<CredentialRepresentation> credentials
) {}
