package ru.rozhi.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import org.springframework.web.service.annotation.PutExchange;
import ru.rozhi.service.dto.KeycloakUserResponse;
import ru.rozhi.controller.dto.UserCreateRequest;
import ru.rozhi.controller.dto.UserUpdateRequest;

import java.util.List;

@HttpExchange("${keycloak.url}/admin/realms/${keycloak.realm}/users")
public interface KeycloakAdminClient {

    @GetExchange("/{id}")
    KeycloakUserResponse getUserById(@PathVariable String id);

    @PutExchange("/{id}")
    void updateUser(@RequestBody UserUpdateRequest user, @PathVariable String id);

    @PostExchange
    void createUser(@RequestBody UserCreateRequest user);

    @DeleteExchange("/{id}")
    void deleteUser(@PathVariable String id);

    @GetExchange
    List<KeycloakUserResponse> getAllUsers();
}
