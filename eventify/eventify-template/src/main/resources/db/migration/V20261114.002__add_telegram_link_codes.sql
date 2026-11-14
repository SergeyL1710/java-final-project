-- ============================================================
-- Цель: поля для привязки Telegram-аккаунта пользователя.
--
-- Детали:
--   - telegram_link_code и срок действия — для будущего подтверждения
--     привязки через бота (эндпоинт POST /user/telegram/link).
--   - telegram_username — результат привязки, заполняется позже.
--
-- Обратный скрипт (down):
--   ALTER TABLE users
--       DROP COLUMN IF EXISTS telegram_link_code,
--       DROP COLUMN IF EXISTS telegram_link_code_expires_at,
--       DROP COLUMN IF EXISTS telegram_username;
-- ============================================================

ALTER TABLE users
    ADD COLUMN telegram_link_code VARCHAR(64),
    ADD COLUMN telegram_link_code_expires_at TIMESTAMPTZ,
    ADD COLUMN telegram_username VARCHAR(255);
