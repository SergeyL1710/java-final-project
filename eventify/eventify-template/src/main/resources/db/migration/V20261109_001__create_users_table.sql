-- ============================================================
-- Цель: таблица пользователей сервиса бронирования.
--
-- Детали:
--   - email уникален (индекс под логин и регистрацию),
--     пароль только в виде BCrypt-хеша, никогда не открытый.
--   - role ограничена значениями USER/ADMIN на уровне БД.
--
-- Обратный скрипт (down):
--   Предполагается, что зависимые таблицы (bookings,
--   notification_preferences) уже удалены миграциями ниже.
--   DROP TABLE IF EXISTS users;
-- ============================================================

CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT users_role_check CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT users_email_unique UNIQUE (email)
);