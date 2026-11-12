package ru.skillbox.eventify.exception;

public class BookingExpiredException extends BusinessException {
    public BookingExpiredException(Long id) {
        super(ErrorCode.CONFLICT,
                "Бронирование id=" + id + " истекло: дедлайн подтверждения прошёл");
    }
}

