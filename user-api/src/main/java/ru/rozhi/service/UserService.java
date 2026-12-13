package ru.rozhi.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rozhi.exception.UserForbiddenException;
import ru.rozhi.service.dto.KeycloakUserResponse;
import ru.rozhi.client.KeycloakAdminClient;
import ru.rozhi.controller.dto.UserCreateRequest;
import ru.rozhi.controller.dto.UserResponse;
import ru.rozhi.controller.dto.UserUpdateRequest;
import ru.rozhi.exception.UserNotFoundException;
import ru.rozhi.utils.MapperUtils;

import java.util.List;

@Service
public class UserService {

    @Autowired
    private KeycloakAdminClient keycloakAdminClient;

    public UserResponse getUserById(String userId) {
        List<KeycloakUserResponse> users = keycloakAdminClient.getAllUsers();
        KeycloakUserResponse user = users.stream()
                .filter(i -> i.id().equals(userId))
                .findFirst()
                .orElseThrow(() -> new UserNotFoundException(userId));

        return MapperUtils.getUserResponse(user);
    }

    public void updateUser(String id, UserUpdateRequest userToUpdate, String userId) {
        List<KeycloakUserResponse> users = keycloakAdminClient.getAllUsers();
        boolean userExists = users.stream()
                .anyMatch(user -> user.id().equals(id));

        if (!userExists) {
            throw new UserNotFoundException(id);
        }

        if (!id.equals(userId)) {
            throw new UserForbiddenException(id);
        }

        keycloakAdminClient.updateUser(userToUpdate, id);
    }

    public void deleteUser(String userId) {
        List<KeycloakUserResponse> users = keycloakAdminClient.getAllUsers();
        boolean userExists = users.stream()
                .anyMatch(user -> user.id().equals(userId));

        if (!userExists) {
            throw new UserNotFoundException(userId);
        }
        keycloakAdminClient.deleteUser(userId);
    }

    public void createUser(UserCreateRequest user) {
        keycloakAdminClient.createUser(user);
    }

    public List<UserResponse> getAllUsers() {
        List<KeycloakUserResponse> users = keycloakAdminClient.getAllUsers();

        return users.stream().map(MapperUtils::getUserResponse).toList();
    }
}
