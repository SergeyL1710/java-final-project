package ru.skillbox.eventify.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skillbox.eventify.dto.AuthResponse;
import ru.skillbox.eventify.dto.LoginRequest;
import ru.skillbox.eventify.dto.RegisterRequest;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.entity.UserRole;
import ru.skillbox.eventify.exception.InvalidCredentialsException;
import ru.skillbox.eventify.exception.RegisterValidationException;
import ru.skillbox.eventify.exception.UserAlreadyExistsException;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.security.JwtService;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String EMAIL = "user@test.com";
    private static final String PASSWORD = "password123";
    private static final String HASH = "$2a$10$hashedvalue";
    private static final String TOKEN = "jwt-token";

    @Mock
    private UserRepository userRepository;
    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @InjectMocks
    private AuthServiceImpl service;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setEmail(EMAIL);
        user.setPasswordHash(HASH);
    }

    // ---------- register ----------

    @Test
    @DisplayName("Успешная регистрация: пароль хешируется, токен и роль отдаём")
    void register_success() {
        RegisterRequest request = new RegisterRequest(EMAIL, PASSWORD);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn(TOKEN);

        AuthResponse response = service.register(request);

        assertThat(response.token()).isEqualTo(TOKEN);
        verify(passwordEncoder).encode(PASSWORD);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo(HASH);
        assertThat(captor.getValue().getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(captor.getValue().getRole()).isEqualTo(UserRole.USER);
    }

    @Test
    @DisplayName("Регистрация: email уже занят — UserAlreadyExistsException, save не вызывается")
    void register_duplicateEmail_throws() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest(EMAIL, PASSWORD)))
                .isInstanceOf(UserAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("Регистрация: некорректный email — валидационная ошибка до запроса в БД")
    void register_invalidEmail_throws() {
        assertThatThrownBy(() -> service.register(new RegisterRequest("не-email", PASSWORD)))
                .isInstanceOf(RegisterValidationException.class);

        verify(userRepository, never()).existsByEmail(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Регистрация: пароль короче 8 символов — валидационная ошибка")
    void register_shortPassword_throws() {
        assertThatThrownBy(() -> service.register(new RegisterRequest(EMAIL, "short1")))
                .isInstanceOf(RegisterValidationException.class);

        verify(userRepository, never()).existsByEmail(anyString());
    }

    @Test
    @DisplayName("Регистрация: null-пароль — валидационная ошибка")
    void register_nullPassword_throws() {
        assertThatThrownBy(() -> service.register(new RegisterRequest(EMAIL, null)))
                .isInstanceOf(RegisterValidationException.class);
    }

    // ---------- login ----------

    @Test
    @DisplayName("Успешный вход: пароль сверяется с хешем, токен отдаётся")
    void login_success() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn(TOKEN);

        AuthResponse response = service.login(new LoginRequest(EMAIL, PASSWORD));

        assertThat(response.token()).isEqualTo(TOKEN);
        assertThat(response.role()).isEqualTo(user.getRole().name());
    }

    @Test
    @DisplayName("Вход: неверный пароль — InvalidCredentialsException, токен не генерируется")
    void login_wrongPassword_throws() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    @DisplayName("Вход: неизвестный email — InvalidCredentialsException, БД-хеш не проверяется")
    void login_unknownEmail_throws() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }
}
