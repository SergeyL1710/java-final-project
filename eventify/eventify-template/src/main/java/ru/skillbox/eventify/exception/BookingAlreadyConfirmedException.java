package ru.skillbox.eventify.exception;

public class BookingAlreadyConfirmedException extends BusinessException {
    public BookingAlreadyConfirmedException(Long id) {
        super(ErrorCode.CONFLICT, "Бронирование id=" + id + " уже подтверждено");
    }
}

