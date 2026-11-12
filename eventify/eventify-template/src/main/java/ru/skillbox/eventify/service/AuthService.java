package ru.skillbox.eventify.service;

import ru.skillbox.eventify.dto.AuthResponse;
import ru.skillbox.eventify.dto.LoginRequest;
import ru.skillbox.eventify.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}

