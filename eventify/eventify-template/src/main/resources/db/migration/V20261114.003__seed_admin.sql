-- ============================================================
-- Цель: создать стартовую учётную запись администратора.
--
-- Детали:
--   - Логин/пароль совпадают с тестовыми аккаунтами фронтенда
--     booking-ui: admin@example.com / password123.
--   - Пароль хранится хешем BCrypt (в открытом виде не храним).
--   - ON CONFLICT DO NOTHING делает миграцию идемпотентной:
--     повторный запуск и перезапуск приложения ничего не ломают.
--
-- Обратный скрипт (down):
--   DELETE FROM users WHERE email = 'admin@example.com' AND role = 'ADMIN';
-- ============================================================

INSERT INTO users (email, password_hash, role)
VALUES ('admin@example.com', '$2a$10$2tfGO0jacifJUGqEA1p7YOPmy7RYqPMoNkr3vKQ0EWUKDJd4Brfbq', 'ADMIN')
ON CONFLICT (email) DO NOTHING;
