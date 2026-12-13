package ru.rozhi.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import ru.rozhi.controller.dto.UserCreateRequest;
import ru.rozhi.controller.dto.UserResponse;
import ru.rozhi.controller.dto.UserUpdateRequest;
import ru.rozhi.service.UserService;

import java.util.List;

@RestController
public class UserController {

    private static final String USER_PATH = "/{id}";

    @Autowired
    private UserService userService;

    @GetMapping(USER_PATH)
    public UserResponse getUserById(@PathVariable String id) {
        return userService.getUserById(id);
    }

    @PostMapping
    public void createUser(@RequestBody UserCreateRequest user) {
        userService.createUser(user);
    }

    @PutMapping(USER_PATH)
    public void updateUser(
            @RequestBody UserUpdateRequest user,
            @PathVariable String id,
            @RequestHeader("X-User-Id") String userId
    ) {
        userService.updateUser(id, user, userId);
    }

    @DeleteMapping(USER_PATH)
    public void deleteUser(@PathVariable String id) {
        userService.deleteUser(id);
    }

    @GetMapping
    public List<UserResponse> getAllUsers() {
        return userService.getAllUsers();
    }
}