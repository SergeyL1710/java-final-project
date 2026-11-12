package ru.skillbox.eventify.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skillbox.eventify.entity.NotificationPreferences;

public interface NotificationPreferencesRepository extends JpaRepository<NotificationPreferences, Long> {

    // findById(Long) от JpaRepository уже покрывает GET/PUT/DELETE /user/notifications
}

