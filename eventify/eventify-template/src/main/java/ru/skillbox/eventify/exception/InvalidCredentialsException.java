package ru.skillbox.eventify.exception;

public class InvalidCredentialsException extends BusinessException {
    public InvalidCredentialsException() {
        super(ErrorCode.UNAUTHORIZED, "Неверное имя пользователя или пароль");
    }
}

