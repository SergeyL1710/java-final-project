package ru.skillbox.eventify.exception;

/**
 * Ошибка валидации логина или пароля при регистрации.
 * Спецификация требует отвечать 404 на некорректные данные регистрации.
 */
public class RegisterValidationException extends BusinessException {
    public RegisterValidationException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }
}

