package ru.skillbox.eventify.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.eventify.dto.AuthResponse;
import ru.skillbox.eventify.dto.LoginRequest;
import ru.skillbox.eventify.dto.RegisterRequest;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.exception.InvalidCredentialsException;
import ru.skillbox.eventify.exception.RegisterValidationException;
import ru.skillbox.eventify.exception.UserAlreadyExistsException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.JwtService;
import ru.skillbox.eventify.service.AuthService;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.debug("Регистрация пользователя {}", request.email());
        validateRegisterRequest(request);

        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException(request.email());
        }
        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);
        log.info("Пользователь {} зарегистрирован", saved.getEmail());
        return new AuthResponse(jwtService.generateToken(saved), saved.getRole().name());
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request.email() == null || request.email().isBlank()
                || !request.email().matches("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$")) {
            throw new RegisterValidationException("Ошибка валидации логина или пароля");
        }
        if (request.password() == null || request.password().length() < 8) {
            throw new RegisterValidationException("Ошибка валидации логина или пароля");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        log.debug("Вход пользователя {}", request.email());
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return new AuthResponse(jwtService.generateToken(user), user.getRole().name());
    }
}

