package ru.skillbox.eventify.exception;

public class UserAlreadyExistsException extends BusinessException {
    public UserAlreadyExistsException(String email) {
        super(ErrorCode.CONFLICT, "Пользователь с email " + email + " уже зарегистрирован");
    }
}

