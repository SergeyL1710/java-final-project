package ru.skillbox.eventify.exception;

public class NotEnoughTicketsException extends BusinessException {
    public NotEnoughTicketsException(int requested, int available) {
        super(ErrorCode.BUSINESS_RULE_VIOLATION,
                "Недостаточно мест: запрошено " + requested + ", доступно " + available);
    }
}

