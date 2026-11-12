package ru.skillbox.eventify.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.eventify.dto.NotificationPreferencesDto;
import ru.skillbox.eventify.entity.NotificationPreferences;
import ru.skillbox.eventify.entity.User;
import ru.skillbox.eventify.exception.ResourceNotFoundException;
import ru.skillbox.eventify.mapper.NotificationPreferencesMapper;
import ru.skillbox.eventify.repository.NotificationPreferencesRepository;
import ru.skillbox.eventify.repository.UserRepository;
import ru.skillbox.eventify.service.NotificationPreferencesService;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationPreferencesServiceImpl implements NotificationPreferencesService {

    private final NotificationPreferencesRepository preferencesRepository;
    private final UserRepository userRepository;
    private final NotificationPreferencesMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public NotificationPreferencesDto getPreferences(Long userId) {
        return preferencesRepository.findById(userId)
                .map(mapper::toDto)
                .orElseGet(() -> NotificationPreferencesDto.builder()
                        .notifyNewEvents(true)
                        .notifyUpcoming(true)
                        .notifyBeforeHours(24)
                        .build());
    }

    @Override
    @Transactional
    public NotificationPreferencesDto updatePreferences(Long userId, NotificationPreferencesDto dto) {
        log.debug("Обновление настроек уведомлений пользователя {}", userId);
        User user = userRepository.findById(userId).orElseThrow(
                () -> new ResourceNotFoundException("Пользователь", userId));
        NotificationPreferences prefs = preferencesRepository.findById(userId)
                .orElseGet(() -> {
                    var fresh = new NotificationPreferences();
                    fresh.setUser(user);
                    return fresh;
                });
        prefs.setNotifyNewEvents(dto.notifyNewEvents());
        prefs.setNotifyUpcoming(dto.notifyUpcoming());
        prefs.setNotifyBeforeHours(dto.notifyBeforeHours());
        return mapper.toDto(preferencesRepository.save(prefs));
    }

    @Override
    @Transactional
    public void deletePreferences(Long userId) {
        preferencesRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Настройки уведомлений", userId));
        preferencesRepository.deleteById(userId);
    }
}

