-- ============================================================
-- Цель: наполнить систему стартовыми мероприятиями — чтобы после
-- docker-compose up -d было что смотреть и бронировать без ручного ввода.
--
-- Детали:
--   - available_tickets = total_tickets: бронирований предсоздавать не нужно.
--   - Все даты в будущем относительно момента написания (ноябрь 2026).
--   - Локации привязаны по имени через подзапрос — без хардкода id.
--   - Идемпотентность через WHERE NOT EXISTS по названию.
--
-- Обратный скрипт (down):
--   DELETE FROM events WHERE title IN (
--       'Поэтический вечер «Свет над Доном»',
--       'Камерный концерт «Зимние струнные»',
--       'Новогоднее цирковое шоу «Северное сияние»',
--       'Стендап «Тёплый вечер в Авроре»',
--       'Фестиваль «Джаз над Доном»',
--       'Спектакль «Гранатовый браслет»'
--   );
-- ============================================================

INSERT INTO events (title, description, date_time, total_tickets, available_tickets, cover_url, location_id)
SELECT 'Поэтический вечер «Свет над Доном»',
       'Камерный вечер современной поэзии и живой музыки. Шесть авторов, приглушённый свет и тёплая атмосфера, за которую мы любим малые сцены.',
       TIMESTAMPTZ '2026-11-28 18:00:00+03',
       80, 80, NULL,
       (SELECT id FROM locations WHERE name = 'Театр драмы им. Максима Горького')
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title = 'Поэтический вечер «Свет над Доном»');

INSERT INTO events (title, description, date_time, total_tickets, available_tickets, cover_url, location_id)
SELECT 'Камерный концерт «Зимние струнные»',
       'Струнный квартет и зимняя программа: Чайковский, Шостакович и премьера молодого композитора.',
       TIMESTAMPTZ '2026-12-12 19:00:00+03',
       150, 150, NULL,
       (SELECT id FROM locations WHERE name = 'Ростовская государственная филармония')
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title = 'Камерный концерт «Зимние струнные»');

INSERT INTO events (title, description, date_time, total_tickets, available_tickets, cover_url, location_id)
SELECT 'Новогоднее цирковое шоу «Северное сияние»',
       'Семейное новогоднее представление: акробаты, дрессированные животные и главный герой — полярный медведь.',
       TIMESTAMPTZ '2026-12-27 11:00:00+03',
       1200, 1200, NULL,
       (SELECT id FROM locations WHERE name = 'Ростовский цирк')
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title = 'Новогоднее цирковое шоу «Северное сияние»');

INSERT INTO events (title, description, date_time, total_tickets, available_tickets, cover_url, location_id)
SELECT 'Стендап «Тёплый вечер в Авроре»',
       'Выступление трёх резидентов ростовской стендап-сцены. Взрослый юмор, бар открывается за час до начала.',
       TIMESTAMPTZ '2027-01-16 20:00:00+03',
       200, 200, NULL,
       (SELECT id FROM locations WHERE name = 'Кинотеатр «Аврора»')
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title = 'Стендап «Тёплый вечер в Авроре»');

INSERT INTO events (title, description, date_time, total_tickets, available_tickets, cover_url, location_id)
SELECT 'Фестиваль «Джаз над Доном»',
       'Дневной open-air фестиваль: четыре коллектива, гастрономическая улица и виды на набережную.',
       TIMESTAMPTZ '2027-02-13 14:00:00+03',
       800, 800, NULL,
       (SELECT id FROM locations WHERE name = 'Театр драмы им. Максима Горького')
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title = 'Фестиваль «Джаз над Доном»');

INSERT INTO events (title, description, date_time, total_tickets, available_tickets, cover_url, location_id)
SELECT 'Спектакль «Гранатовый браслет»',
       'Сценическая версия повести Куприна. Премьера сезона большой сцены.',
       TIMESTAMPTZ '2027-03-01 18:30:00+03',
       600, 600, NULL,
       (SELECT id FROM locations WHERE name = 'Театр драмы им. Максима Горького')
WHERE NOT EXISTS (SELECT 1 FROM events WHERE title = 'Спектакль «Гранатовый браслет»');
