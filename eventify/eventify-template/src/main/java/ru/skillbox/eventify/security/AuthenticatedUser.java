package ru.skillbox.eventify.security;

/**
 * Идентификационные данные текущего пользователя из JWT-claims.
 * Кладётся фильтром в details аутентификации, чтобы контроллеры
 * получали идентификатор пользователя без обращения к БД.
 */
public record AuthenticatedUser(String email, Long userId) {
}

