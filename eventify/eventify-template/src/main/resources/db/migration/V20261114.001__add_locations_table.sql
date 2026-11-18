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
--   DROP INDEX IF EXISTS events_location_id_idx;
--   ALTER TABLE events DROP COLUMN IF EXISTS location_id;
--   DROP INDEX IF EXISTS locations_name_idx;
--   DROP TABLE IF EXISTS locations;
-- ============================================================

CREATE TABLE locations (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    address     VARCHAR(500) NOT NULL,
    capacity    INT CHECK (capacity > 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX locations_name_idx ON locations (name);

ALTER TABLE events
    ADD COLUMN location_id BIGINT REFERENCES locations (id) ON DELETE SET NULL;

CREATE INDEX events_location_id_idx ON events (location_id);
