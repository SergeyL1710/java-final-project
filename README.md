# Eventify — сервис бронирования билетов

Pet-проект: фулстек-приложение для бронирования билетов на мероприятия.
Регистрация и вход (JWT), каталог событий с пагинацией, бронирование
с атомарным резервом мест, TTL броней с автоснятием, админ-панель
(управление событиями и бронями), настройки уведомлений.

## Структура
- [eventify/eventify-template](eventify/eventify-template) — **backend**: Spring Boot, PostgreSQL, Flyway, JWT, Docker Compose, OpenAPI. Автотесты: 143 (JUnit 5, Mockito) — покрытие контроллеров, сервисов, планировщика броней и обработки исключений. Подробное описание и запуск — в [README бэкенда](eventify/eventify-template/README.md).
- [eventify/booking-ui](eventify/booking-ui) — **frontend**: React + TypeScript, React Router, Tailwind CSS. Режимы работы: моки (демо) или реальный API.

## Быстрый старт
Backend: см. [README бэкенда](eventify/eventify-template/README.md) — `docker compose up --build -d`, Swagger UI на `/swagger-ui.html`.
Frontend: `cd eventify/booking-ui && npm install && npm run start:backend` (нужен запущенный бэкенд на 8080) или `npm run start:mocks` для демо без бэкенда.
