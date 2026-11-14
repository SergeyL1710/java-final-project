-- ============================================================
-- Цель: наполнить справочник локаций стартовыми площадками Ростова-на-Дону.
--
-- Детали:
--   - Идемпотентность через WHERE NOT EXISTS по имени.
--   - capacity — ёмкость зала, не участвует в API (спека локаций не описывает),
--     лежит в схеме для будущих расширений (выбор мест, скидки).
--
-- Обратный скрипт (down):
--   DELETE FROM locations WHERE name IN (
--       'Театр драмы им. Максима Горького',
--       'Кинотеатр «Аврора»',
--       'Ростовский цирк',
--       'Ростовская государственная филармония'
--   );
-- ============================================================

INSERT INTO locations (name, address, capacity)
SELECT 'Театр драмы им. Максима Горького', 'Ростов-на-Дону, Театральная площадь, 1', 1000
WHERE NOT EXISTS (SELECT 1 FROM locations WHERE name = 'Театр драмы им. Максима Горького');

INSERT INTO locations (name, address, capacity)
SELECT 'Кинотеатр «Аврора»', 'Ростов-на-Дону, пр. Будённовский, 49А', 500
WHERE NOT EXISTS (SELECT 1 FROM locations WHERE name = 'Кинотеатр «Аврора»');

INSERT INTO locations (name, address, capacity)
SELECT 'Ростовский цирк', 'Ростов-на-Дону, пр. Будённовский, 45', 1500
WHERE NOT EXISTS (SELECT 1 FROM locations WHERE name = 'Ростовский цирк');

INSERT INTO locations (name, address, capacity)
SELECT 'Ростовская государственная филармония', 'Ростов-на-Дону, пр. Будённовский, 66', 400
WHERE NOT EXISTS (SELECT 1 FROM locations WHERE name = 'Ростовская государственная филармония');
