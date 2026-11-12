package ru.skillbox.eventify.exception;

public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String resource, Object id) {
        super(ErrorCode.NOT_FOUND, resource + " с id=" + id + " не найден");
    }
}

