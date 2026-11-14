-- ============================================================
-- Цель: добавить справочник локаций и связать мероприятия с локациями.
--
-- Детали:
--   - Таблица locations: name, address, capacity (ёмкость зала), created_at.
--   - events.location_id — nullable FK: локация не обязательна,
--     удаление локации не сносит мероприятия (ON DELETE SET NULL).
--   - Индексы: по имени локации (поиск), по location_id у мероприятий (JOIN).
--
-- Обратный скрипт (down):
--   DROP INDEX IF EXISTS idx_events_location_id;
--   ALTER TABLE events DROP COLUMN IF EXISTS location_id;
--   DROP INDEX IF EXISTS idx_locations_name;
--   DROP TABLE IF EXISTS locations;
-- ============================================================

CREATE TABLE locations (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    address     VARCHAR(500) NOT NULL,
    capacity    INT CHECK (capacity > 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_locations_name ON locations (name);

ALTER TABLE events
    ADD COLUMN location_id BIGINT REFERENCES locations (id) ON DELETE SET NULL;

CREATE INDEX idx_events_location_id ON events (location_id);
