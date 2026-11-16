package ru.skillbox.eventify.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skillbox.eventify.dto.NotificationPreferencesDto;
import ru.skillbox.eventify.entity.NotificationPreferences;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.mapper.NotificationPreferencesMapper;
import ru.skillbox.eventify.repository.NotificationPreferencesRepository;
import ru.skillbox.eventify.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationPreferencesServiceImplTest {

    private static final Long USER_ID = 1L;

    @Mock
    private NotificationPreferencesRepository preferencesRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationPreferencesMapper mapper;
    @InjectMocks
    private NotificationPreferencesServiceImpl service;

    private User user;
    private NotificationPreferences prefs;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(USER_ID);
        user.setEmail("user@test.com");

        prefs = new NotificationPreferences();
        prefs.setUser(user);
        prefs.setNotifyNewEvents(false);
        prefs.setNotifyUpcoming(true);
        prefs.setNotifyBeforeHours(3);
    }

    // ---------- getPreferences ----------

    @Test
    @DisplayName("Настройки есть — возвращаются через маппер")
    void getPreferences_existing_returnsDto() {
        NotificationPreferencesDto dto = NotificationPreferencesDto.builder()
                .notifyNewEvents(false).notifyUpcoming(true).notifyBeforeHours(3)
                .build();
        when(preferencesRepository.findById(USER_ID)).thenReturn(Optional.of(prefs));
        when(mapper.toDto(prefs)).thenReturn(dto);

        NotificationPreferencesDto result = service.getPreferences(USER_ID);

        assertThat(result).isSameAs(dto);
    }

    @Test
    @DisplayName("Настроек нет — отдаются дефолты: оба true, 24 часа")
    void getPreferences_missing_returnsDefaults() {
        when(preferencesRepository.findById(USER_ID)).thenReturn(Optional.empty());

        NotificationPreferencesDto result = service.getPreferences(USER_ID);

        assertThat(result.notifyNewEvents()).isTrue();
        assertThat(result.notifyUpcoming()).isTrue();
        assertThat(result.notifyBeforeHours()).isEqualTo(24);
        verify(mapper, never()).toDto(any());
    }

    // ---------- updatePreferences ----------

    @Test
    @DisplayName("Обновление существующих настроек: поля перезаписаны, save вызван")
    void updatePreferences_existing_overwrites() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(preferencesRepository.findById(USER_ID)).thenReturn(Optional.of(prefs));
        when(preferencesRepository.save(prefs)).thenReturn(prefs);
        NotificationPreferencesDto incoming = NotificationPreferencesDto.builder()
                .notifyNewEvents(true).notifyUpcoming(false).notifyBeforeHours(12)
                .build();
        NotificationPreferencesDto expected = NotificationPreferencesDto.builder()
                .notifyNewEvents(true).notifyUpcoming(false).notifyBeforeHours(12)
                .build();
        when(mapper.toDto(prefs)).thenReturn(expected);

        NotificationPreferencesDto result = service.updatePreferences(USER_ID, incoming);

        assertThat(result).isSameAs(expected);
        assertThat(prefs.getNotifyNewEvents()).isTrue();
        assertThat(prefs.getNotifyUpcoming()).isFalse();
        assertThat(prefs.getNotifyBeforeHours()).isEqualTo(12);
        verify(preferencesRepository).save(prefs);
    }

    @Test
    @DisplayName("Обновление без существующих настроек: создаётся новая запись, привязана к пользователю")
    void updatePreferences_missing_createsNew() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(preferencesRepository.findById(USER_ID)).thenReturn(Optional.empty());
        when(preferencesRepository.save(any(NotificationPreferences.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        NotificationPreferencesDto incoming = NotificationPreferencesDto.builder()
                .notifyNewEvents(false).notifyUpcoming(false).notifyBeforeHours(1)
                .build();
        when(mapper.toDto(any(NotificationPreferences.class))).thenReturn(incoming);

        service.updatePreferences(USER_ID, incoming);

        ArgumentCaptor<NotificationPreferences> captor =
                ArgumentCaptor.forClass(NotificationPreferences.class);
        verify(preferencesRepository).save(captor.capture());
        NotificationPreferences saved = captor.getValue();
        assertThat(saved.getUser()).isEqualTo(user);
        assertThat(saved.getNotifyNewEvents()).isFalse();
        assertThat(saved.getNotifyUpcoming()).isFalse();
        assertThat(saved.getNotifyBeforeHours()).isEqualTo(1);
    }

    @Test
    @DisplayName("Обновление: пользователь не найден — 404, save не вызывается")
    void updatePreferences_userNotFound_throws() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updatePreferences(USER_ID,
                NotificationPreferencesDto.builder()
                        .notifyNewEvents(true).notifyUpcoming(true).notifyBeforeHours(24)
                        .build()))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(preferencesRepository, never()).save(any());
    }

    // ---------- deletePreferences ----------

    @Test
    @DisplayName("Удаление существующих настроек — deleteById вызван")
    void deletePreferences_existing_success() {
        when(preferencesRepository.findById(USER_ID)).thenReturn(Optional.of(prefs));

        service.deletePreferences(USER_ID);

        verify(preferencesRepository).deleteById(USER_ID);
    }

    @Test
    @DisplayName("Удаление несуществующих настроек — 404, deleteById не вызывается")
    void deletePreferences_missing_throws() {
        when(preferencesRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deletePreferences(USER_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(preferencesRepository, never()).deleteById(any());
    }
}
