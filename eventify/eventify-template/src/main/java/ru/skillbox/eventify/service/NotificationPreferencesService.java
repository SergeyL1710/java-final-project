package ru.skillbox.eventify.service;

import ru.skillbox.eventify.dto.NotificationPreferencesDto;

public interface NotificationPreferencesService {

    NotificationPreferencesDto getPreferences(Long userId);

    NotificationPreferencesDto updatePreferences(Long userId, NotificationPreferencesDto preferences);

    void deletePreferences(Long userId);
}

