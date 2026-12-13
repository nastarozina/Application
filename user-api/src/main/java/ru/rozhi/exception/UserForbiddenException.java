package ru.rozhi.exception;

public class UserForbiddenException extends ForbiddenException {
    public UserForbiddenException(String userId) {
        super("USER_FORBIDDEN", "Access to user " +  userId + " is forbidden.");
    }
}
