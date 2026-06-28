# Cloud Storage Backend

REST API сервис для облачного хранилища файлов.

## Технологии

- Java 21
- Spring Boot 3.2.3
- Spring Security 6
- JWT (JSON Web Tokens)
- PostgreSQL 15
- JPA/Hibernate
- Flyway (миграции)
- Docker & Docker Compose
- Testcontainers

## Запуск

### Через Docker Compose (рекомендуемый способ)

```bash
# Сборка проекта
mvn clean package

# Запуск с Docker Compose
docker-compose up -d