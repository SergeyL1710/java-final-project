package ru.skillbox.eventify.mapper;

import org.mapstruct.Mapper;
import ru.skillbox.eventify.dto.NotificationPreferencesDto;
import ru.skillbox.eventify.entity.NotificationPreferences;

@Mapper(componentModel = "spring")
public interface NotificationPreferencesMapper {

    NotificationPreferencesDto toDto(NotificationPreferences entity);
}

