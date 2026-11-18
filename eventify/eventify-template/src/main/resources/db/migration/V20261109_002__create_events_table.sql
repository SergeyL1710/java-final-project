-- ============================================================
-- Цель: мероприятия. total_tickets задаётся админом, available_tickets —
-- остаток, который уменьшается при бронировании и восстанавливается при отмене.
--
-- Детали:
--   - events_available_check — страховка от оверселлинга на уровне БД:
--     остаток не уйдёт в минус и не превысит лимит.
--   - Индекс по date_time — под главный сценарий: список мероприятий
--     по дате с пагинацией.
--
-- Обратный скрипт (down):
--   DROP INDEX IF EXISTS events_date_time_idx;
--   DROP TABLE IF EXISTS events;
-- ============================================================

CREATE TABLE events (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title             VARCHAR(100) NOT NULL,
    description       TEXT,
    date_time         TIMESTAMPTZ  NOT NULL,
    total_tickets     INT          NOT NULL,
    available_tickets INT          NOT NULL,
    cover_url         VARCHAR(2048),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT events_tickets_check CHECK (total_tickets > 0),
    CONSTRAINT events_available_check CHECK (available_tickets >= 0 AND available_tickets <= total_tickets)
);

CREATE INDEX events_date_time_idx ON events (date_time);