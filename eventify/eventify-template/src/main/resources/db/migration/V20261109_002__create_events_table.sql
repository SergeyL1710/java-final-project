-- Мероприятия: total_tickets задаётся админом, available_tickets —
-- остаток, который уменьшается при бронировании и восстанавливается при отмене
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

-- Главный сценарий: список мероприятий по дате с пагинацией
CREATE INDEX events_date_time_idx ON events (date_time);