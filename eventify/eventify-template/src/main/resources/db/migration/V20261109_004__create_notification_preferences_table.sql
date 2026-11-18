-- ============================================================
-- Цель: настройки уведомлений, связь 1:1 с пользователем.
--
-- Детали:
--   - user_id как PK: одновременно ключ, гарантия 1:1 и индекс под джойн.
--   - ON DELETE CASCADE — настройки удаляются вместе с пользователем.
--   - notify_before_hours ограничен 1..24 — продуктовое ограничение
--     «за сколько часов напоминание».
--
-- Обратный скрипт (down):
--   DROP TABLE IF EXISTS notification_preferences;
-- ============================================================

CREATE TABLE notification_preferences (
    user_id             BIGINT PRIMARY KEY,
    notify_new_events   BOOLEAN NOT NULL DEFAULT TRUE,
    notify_upcoming     BOOLEAN NOT NULL DEFAULT TRUE,
    notify_before_hours INT    NOT NULL DEFAULT 24,

    CONSTRAINT notification_preferences_user_fk
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT notify_hours_check CHECK (notify_before_hours BETWEEN 1 AND 24)
);