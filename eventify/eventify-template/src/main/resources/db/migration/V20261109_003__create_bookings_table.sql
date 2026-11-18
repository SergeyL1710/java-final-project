-- ============================================================
-- Цель: бронирования. Бронь принадлежит пользователю и мероприятию,
-- expiry_time — дедлайн подтверждения.
--
-- Детали:
--   - customer_email — денормализация: снимок контакта на момент брони,
--     история не меняется при смене email у пользователя.
--   - Частые выборки: брони пользователя, брони мероприятия.
--   - Частичный индекс по NOT confirmed — выборки неподтверждённых
--     для админа и для отмены просроченных броней.
--
-- Обратный скрипт (down):
--   DROP INDEX IF EXISTS bookings_confirmed_idx;
--   DROP INDEX IF EXISTS bookings_event_id_idx;
--   DROP INDEX IF EXISTS bookings_user_id_idx;
--   DROP TABLE IF EXISTS bookings;
-- ============================================================

CREATE TABLE bookings (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    event_id       BIGINT       NOT NULL,
    ticket_count   INT          NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    confirmed      BOOLEAN      NOT NULL DEFAULT FALSE,
    expiry_time    TIMESTAMPTZ  NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT bookings_user_fk  FOREIGN KEY (user_id)  REFERENCES users (id),
    CONSTRAINT bookings_event_fk FOREIGN KEY (event_id) REFERENCES events (id),
    CONSTRAINT bookings_tickets_check CHECK (ticket_count >= 1)
);

CREATE INDEX bookings_user_id_idx  ON bookings (user_id);
CREATE INDEX bookings_event_id_idx ON bookings (event_id);
CREATE INDEX bookings_confirmed_idx ON bookings (confirmed) WHERE NOT confirmed;