package ru.skillbox.eventify.dto;

public record RegisterRequest(
        String email,
        String password) {
}
