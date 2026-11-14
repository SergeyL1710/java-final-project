# Eventify

REST API сервиса бронирования билетов на мероприятия.

## Стек

- Java 21, Spring Boot 4 (Web, Security, Data JPA, Validation, Actuator)
- PostgreSQL 15 + Flyway-миграции
- JWT-аутентификация (jjwt)
- MapStruct, Lombok
- Springdoc OpenAPI (Swagger UI)
- Docker Compose

## Запуск

### Через Docker Compose

```powershell
# 1. Скопируйте шаблон переменных окружения и заполните значения
copy .env.example .env

# 2. Соберите и запустите
docker compose up --build