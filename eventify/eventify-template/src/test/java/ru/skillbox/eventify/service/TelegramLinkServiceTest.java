package ru.skillbox.eventify.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.repository.UserRepository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramLinkServiceTest {

    private static final Long USER_ID = 1L;

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private TelegramLinkService service;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(USER_ID);
        user.setEmail("user@test.com");
    }

    @Test
    @DisplayName("Пользователь не найден — 404")
    void generateLinkCode_userNotFound_throws() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generateLinkCode(USER_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Код: 8 символов из алфавита (без 0/O/1/I)")
    void generateLinkCode_format() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        String code = service.generateLinkCode(USER_ID);

        assertThat(code).hasSize(8);
        assertThat(code).matches("[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}");
    }

    @Test
    @DisplayName("Срок действия кода — 15 минут от текущего времени")
    void generateLinkCode_setsExpiry() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        service.generateLinkCode(USER_ID);

        assertThat(user.getTelegramLinkCodeExpiresAt())
                .isCloseTo(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(15),
                        within(10, ChronoUnit.SECONDS));
    }

    @Test
    @DisplayName("Повторная генерация затирает предыдущий код — активен один")
    void generateLinkCode_overwritesPrevious() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        String first = service.generateLinkCode(USER_ID);
        String second = service.generateLinkCode(USER_ID);

        assertThat(second).isNotEqualTo(first);
        assertThat(user.getTelegramLinkCode()).isEqualTo(second);
    }

    @Test
    @DisplayName("Код сохранён в пользователе")
    void generateLinkCode_persistsOnUser() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        String code = service.generateLinkCode(USER_ID);

        assertThat(user.getTelegramLinkCode()).isEqualTo(code);
    }
}
