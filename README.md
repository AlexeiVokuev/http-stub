# HTTP Stub Application

Высокопроизводительное приложение-заглушка (stub) для тестирования и разработки, оптимизированное для многопоточной работы с поддержкой динамических параметров пути и query параметров.

---

## 📋 Содержание

- [Особенности](#-особенности)
- [Технологии](#-технологии)
- [Быстрый старт](#-быстрый-старт)
- [API Reference](#-api-reference)
- [Примеры использования](#-примеры-использования)
- [Динамические параметры пути](#-динамические-параметры-пути)
- [Query параметры](#-query-параметры)
- [Мониторинг и метрики](#-мониторинг-и-метрики)
- [Docker](#-docker)
- [Docker Compose](#-docker-compose)
- [Конфигурация](#-конфигурация)
- [Производительность](#-производительность)

---

## ✨ Особенности

| | Особенность | Описание |
|---|-------------|----------|
| 🚀 | **Высокая производительность** | Оптимизировано для тысяч параллельных запросов |
| 🔄 | **Динамические параметры пути** | Подстановка path параметров в ответ (`{{id}}`, `{{userId}}`) |
| 🔍 | **Query параметры** | Фильтрация, пагинация, сортировка через query string |
| 🎯 | **Условные ответы** | Разные ответы в зависимости от query параметров |
| ⚡ | **Асинхронная обработка** | Неблокирующие операции с CompletableFuture |
| 📊 | **Мониторинг** | Встроенные метрики через Spring Actuator и Prometheus |
| 🎯 | **Гибкая маршрутизация** | Поддержка wildcard (`*`, `**`) и path параметров (`{id}`) |
| ⏱️ | **Имитация задержек** | Настройка времени ответа для тестирования таймаутов |
| 📈 | **Статистика** | Подсчет количества запросов по клиентам |
| 🐳 | **Docker-ready** | Готов к контейнеризации и оркестрации |

---

## 🛠 Технологии

- **Java 21** (Amazon Corretto)
- **Spring Boot 3.2.3**
- **Maven 3.9+**
- **Docker** / **Docker Compose**
- **Prometheus** + **Grafana** (опционально)

---

## 🚀 Быстрый старт

### Локальный запуск

```bash
# Клонировать репозиторий
git clone <repository-url>
cd http-stub

# Собрать проект
mvn clean package

# Запустить
java -jar target/http-stub-1.0.0.jar
```

### Запуск через Docker

```bash
# Собрать образ
docker build -t http-stub .

# Запустить контейнер
docker run -p 8080:8080 http-stub
```

### Запуск через Docker Compose

```bash
# Запуск в фоне
docker-compose up -d

# Просмотр логов
docker-compose logs -f

# Остановка
docker-compose down
```

---

## 📚 API Reference

### Управление заглушками (Admin API)

#### Создать заглушку

```http
POST /api/admin/stubs
Content-Type: application/json
```

**Параметры запроса:**

| Поле | Тип | Обязательный | Описание |
|------|-----|--------------|----------|
| `path` | string | Да | Путь (поддерживает `{param}`, `*`, `**`) |
| `method` | string | Да | HTTP метод (GET, POST, PUT, DELETE и т.д.) |
| `statusCode` | int | Да | HTTP статус код ответа |
| `responseBody` | string | Да | Тело ответа (поддерживает `{{param}}`) |
| `headers` | object | Нет | Заголовки ответа |
| `delayMs` | int | Нет | Задержка перед ответом в мс |
| `queryParams` | object | Нет | Ожидаемые query параметры |
| `responseTemplates` | object | Нет | Шаблоны ответов для разных query параметров |
| `conditions` | object | Нет | Условия для заглушки |

**Пример запроса:**

```json
{
  "path": "/api/users/{id}",
  "method": "GET",
  "statusCode": 200,
  "responseBody": "{\"id\": {{id}}, \"name\": \"User {{id}}\"}",
  "headers": {
    "Content-Type": "application/json",
    "X-Custom-Header": "value"
  },
  "delayMs": 100,
  "queryParams": {
    "role": "admin",
    "status": "active"
  },
  "responseTemplates": {
    "format=json": "{\"id\": {{id}}, \"format\": \"json\"}",
    "format=xml": "<?xml version=\"1.0\"?><user><id>{{id}}</id></user>"
  }
}
```

#### Получить все заглушки

```http
GET /api/admin/stubs
```

**Пример ответа:**

```json
{
  "GET:/api/users/{id}?role=admin&status=active": {
    "path": "/api/users/{id}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"id\": {{id}}, \"name\": \"User {{id}}\"}",
    "headers": {
      "Content-Type": "application/json"
    },
    "delayMs": 0,
    "queryParams": {
      "role": "admin",
      "status": "active"
    },
    "requestCount": {
      "client-123": 5,
      "client-456": 3
    }
  }
}
```

#### Получить статистику

```http
GET /api/admin/stubs/stats
```

**Пример ответа:**

```json
{
  "totalRequests": 150,
  "activeStubs": 5,
  "threadInfo": {
    "activeThreads": 12,
    "currentThread": "http-nio-8080-exec-3"
  }
}
```

#### Поиск заглушек по query параметрам

```http
GET /api/admin/stubs/search?param1=value1&param2=value2
```

#### Удалить заглушки по query параметрам

```http
DELETE /api/admin/stubs/by-query?param1=value1
```

#### Удалить заглушку

```http
DELETE /api/admin/stubs/{method}/{path}
```

**Пример:**

```bash
# Для пути /api/users/{id} нужно кодировать слеши
curl -X DELETE "http://localhost:8080/api/admin/stubs/GET//api/users/%7Bid%7D"
```

#### Очистить все заглушки

```http
DELETE /api/admin/stubs/clear
```

### Метрики и мониторинг

| Endpoint | Описание |
|----------|----------|
| `GET /actuator/health` | Проверка состояния приложения |
| `GET /actuator/metrics` | Список всех доступных метрик |
| `GET /actuator/metrics/{metric}` | Конкретная метрика |
| `GET /actuator/prometheus` | Метрики в формате Prometheus |

---

## 💡 Примеры использования

### 1. Базовая заглушка

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/hello",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "Hello, World!",
    "headers": {
      "Content-Type": "text/plain"
    }
  }'
```

**Тестирование:**

```bash
curl http://localhost:8080/api/hello
# Ответ: Hello, World!
```

### 2. JSON ответ

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/users",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"users\": [{\"id\": 1, \"name\": \"John\"}, {\"id\": 2, \"name\": \"Jane\"}]}",
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```

**Тестирование:**

```bash
curl http://localhost:8080/api/users | jq .
```

```json
{
  "users": [
    {"id": 1, "name": "John"},
    {"id": 2, "name": "Jane"}
  ]
}
```

### 3. Заглушка с path параметром и динамическим ответом

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/users/{id}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"id\": {{id}}, \"name\": \"User {{id}}\", \"email\": \"user{{id}}@example.com\"}",
    "headers": {
      "Content-Type": "application/json",
      "X-User-ID": "{{id}}"
    }
  }'
```

**Тестирование с разными ID:**

```bash
curl http://localhost:8080/api/users/123
```

```json
{
  "id": 123,
  "name": "User 123",
  "email": "user123@example.com"
}
```

```bash
curl http://localhost:8080/api/users/456
```

```json
{
  "id": 456,
  "name": "User 456",
  "email": "user456@example.com"
}
```

### 4. Заглушка с query параметрами (фильтрация)

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/users",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"users\": [{\"id\": 1, \"name\": \"John\", \"role\": \"admin\"}]}",
    "queryParams": {
      "role": "admin",
      "status": "active"
    }
  }'
```

**Тестирование:**

```bash
# Сработает (все параметры совпадают)
curl "http://localhost:8080/api/users?role=admin&status=active"

# Не сработает (404)
curl "http://localhost:8080/api/users?role=user&status=active"
curl "http://localhost:8080/api/users?role=admin"
```

### 5. Заглушка с несколькими query параметрами

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/products",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"products\": [{\"id\": 1, \"name\": \"Laptop\", \"category\": \"electronics\", \"price\": 999}]}",
    "queryParams": {
      "category": "electronics",
      "inStock": "true",
      "priceFrom": "100",
      "priceTo": "1000"
    }
  }'
```

```bash
# Правильный запрос
curl "http://localhost:8080/api/products?category=electronics&inStock=true&priceFrom=100&priceTo=1000"
```

### 6. Разные ответы для разных query параметров

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/data",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"message\": \"Default response\"}",
    "responseTemplates": {
      "format=json": "{\"data\": \"JSON format\", \"format\": \"json\"}",
      "format=xml": "<?xml version=\"1.0\"?><data>XML format</data>",
      "format=html": "<html><body>HTML format</body></html>",
      "limit=10": "{\"items\": [1,2,3,4,5,6,7,8,9,10]}",
      "limit=100": "{\"items\": [1,2,3,...100]}"
    }
  }'
```

```bash
# Разные ответы в зависимости от format
curl "http://localhost:8080/api/data?format=json"
curl "http://localhost:8080/api/data?format=xml"
curl "http://localhost:8080/api/data?format=html"

# Разные ответы в зависимости от limit
curl "http://localhost:8080/api/data?limit=10"
curl "http://localhost:8080/api/data?limit=100"

# Комбинация параметров
curl "http://localhost:8080/api/data?format=json&limit=10"
```

### 7. Пагинация с query параметрами

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/items",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"page\": {{page}}, \"limit\": {{limit}}, \"items\": [], \"total\": 100}",
    "queryParams": {
      "page": "regex:\\d+",
      "limit": "regex:\\d+"
    }
  }'
```

```bash
# Параметры подставляются в ответ
curl "http://localhost:8080/api/items?page=2&limit=20"
```

```json
{
  "page": 2,
  "limit": 20,
  "items": [],
  "total": 100
}
```

### 8. Сортировка с query параметрами

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/products",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"sort\": \"{{sort}}\", \"order\": \"{{order}}\", \"products\": []}",
    "queryParams": {
      "sort": "regex:name|price|date",
      "order": "regex:asc|desc"
    }
  }'
```

```bash
curl "http://localhost:8080/api/products?sort=price&order=desc"
```

```json
{
  "sort": "price",
  "order": "desc",
  "products": []
}
```

### 9. Фильтрация по диапазону

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/products",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"minPrice\": {{minPrice}}, \"maxPrice\": {{maxPrice}}, \"products\": []}",
    "queryParams": {
      "minPrice": "regex:\\d+",
      "maxPrice": "regex:\\d+"
    }
  }'
```

```bash
curl "http://localhost:8080/api/products?minPrice=100&maxPrice=500"
```

```json
{
  "minPrice": 100,
  "maxPrice": 500,
  "products": []
}
```

### 10. Комбинация path и query параметров

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/users/{userId}/orders",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"userId\": {{userId}}, \"status\": \"{{status}}\", \"page\": {{page}}, \"orders\": []}",
    "queryParams": {
      "status": "regex:pending|completed|cancelled",
      "page": "regex:\\d+"
    }
  }'
```

```bash
# userId из path, status и page из query
curl "http://localhost:8080/api/users/123/orders?status=pending&page=2"
```

```json
{
  "userId": 123,
  "status": "pending",
  "page": 2,
  "orders": []
}
```

### 11. Поиск с query параметрами

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/search",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"query\": \"{{q}}\", \"fields\": \"{{fields}}\", \"results\": []}",
    "queryParams": {
      "q": "regex:.+",
      "fields": "regex:name|description|tags"
    }
  }'
```

```bash
curl "http://localhost:8080/api/search?q=laptop&fields=name,description"
```

```json
{
  "query": "laptop",
  "fields": "name,description",
  "results": []
}
```

### 12. Регулярные выражения в query параметрах

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/validate",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"valid\": true, \"email\": \"{{email}}\"}",
    "queryParams": {
      "email": "regex:^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$",
      "phone": "regex:^\\+?[0-9]{10,15}$"
    }
  }'
```

```bash
# Валидный email и телефон
curl "http://localhost:8080/api/validate?email=user@example.com&phone=+1234567890"

# Невалидные - 404
curl "http://localhost:8080/api/validate?email=invalid-email&phone=123"
```

### 13. Множественные значения query параметров

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/filter",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"categories\": [{{categories}}], \"filtered\": true}",
    "queryParams": {
      "category": "regex:.*"
    }
  }'
```

```bash
# Множественные значения category
curl "http://localhost:8080/api/filter?category=electronics&category=books&category=clothing"
```

---

## 🔄 Динамические параметры пути

### Синтаксис

- `{param}` - в пути для обозначения динамического параметра
- `{{param}}` - в теле ответа или заголовках для подстановки значения

### Примеры шаблонов

| Шаблон | Пример URL | Извлеченные параметры |
|--------|------------|----------------------|
| `/api/users/{id}` | `/api/users/123` | `{id: 123}` |
| `/api/users/{userId}/posts/{postId}` | `/api/users/123/posts/456` | `{userId: 123, postId: 456}` |
| `/api/*/status` | `/api/users/status` | `{wildcard: "users"}` |
| `/api/v{version}/data` | `/api/v1/data` | `{version: "1"}` |

### Использование в ответе

```json
{
  "id": {{id}},
  "userId": {{userId}},
  "postId": {{postId}},
  "message": "Hello user {{userId}}, this is post {{postId}}",
  "links": {
    "self": "/api/users/{{userId}}/posts/{{postId}}",
    "user": "/api/users/{{userId}}"
  }
}
```

---

## 🔍 Query параметры

### Синтаксис

- В конфигурации: `"queryParams": {"param": "value"}` - точное совпадение
- В конфигурации: `"queryParams": {"param": "regex:pattern"}` - регулярное выражение
- В ответе: `{{param}}` - подстановка значения query параметра

### Примеры использования

| Тип | Конфигурация | Пример URL |
|-----|--------------|------------|
| Точное совпадение | `{"role": "admin"}` | `?role=admin` |
| Несколько параметров | `{"role": "admin", "status": "active"}` | `?role=admin&status=active` |
| Регулярное выражение | `{"page": "regex:\\d+"}` | `?page=123` |
| Несколько значений | `{"category": "regex:.*"}` (в коде) | `?category=a&category=b` |

### Приоритет обработки

1. Сначала проверяется соответствие path
2. Затем проверяются query параметры (если указаны)
3. Выбирается подходящий шаблон ответа из `responseTemplates`
4. Производится подстановка параметров в ответ

---

## 📊 Мониторинг и метрики

### Health Check

```bash
curl http://localhost:8080/actuator/health | jq .
```

```json
{
  "status": "UP"
}
```

### Основные метрики

```bash
# Все метрики
curl http://localhost:8080/actuator/metrics | jq '.names'
```

```bash
# HTTP запросы
curl http://localhost:8080/actuator/metrics/http.server.requests | jq .
```

```bash
# Потоки JVM
curl http://localhost:8080/actuator/metrics/jvm.threads.live
```

```bash
# Память
curl http://localhost:8080/actuator/metrics/jvm.memory.used
```

### Prometheus метрики

```bash
curl http://localhost:8080/actuator/prometheus
```

### Статистика заглушек

```bash
# Количество созданных заглушек
curl -s http://localhost:8080/api/admin/stubs | jq 'length'

# Общее количество запросов
curl -s http://localhost:8080/api/admin/stubs/stats | jq '.totalRequests'

# Топ клиентов по запросам
curl -s http://localhost:8080/api/admin/stubs | jq '.[] | .requestCount'
```

### Поиск заглушек по query параметрам

```bash
# Найти все заглушки с определенными query параметрами
curl "http://localhost:8080/api/admin/stubs/search?role=admin&status=active"
```

---

## 🐳 Docker

### Dockerfile

```dockerfile
# Этап сборки
FROM maven:3.9.9-amazoncorretto-21 AS builder

WORKDIR /app

# Копируем файлы проекта
COPY pom.xml .
COPY src ./src

# Скачиваем зависимости и собираем проект
RUN mvn clean package -DskipTests

# Финальный образ
FROM amazoncorretto:21-alpine

WORKDIR /app

# Копируем собранный jar
COPY --from=builder /app/target/*.jar app.jar

# Добавляем пользователя
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Оптимизации JVM
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC"

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

### .dockerignore

```dockerignore
target/
*.log
*.class
.idea/
*.iml
.mvn/
mvnw
mvnw.cmd
README.md
HELP.md
test-output/
.DS_Store
*.swp
*.swo
*~
logs/
data/
```

---

## 🐳 Docker Compose

### docker-compose.yml

```yaml
version: '3.8'

services:
  http-stub:
    build: 
      context: .
      dockerfile: Dockerfile
      args:
        - BUILD_VERSION=1.0.0
    container_name: http-stub-app
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - JAVA_OPTS=-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC
      - TZ=Europe/Moscow
    volumes:
      - ./logs:/app/logs
      - ./data:/app/data
    networks:
      - stub-network
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s
      timeout: 10s
      retries: 3
      start_period: 40s
    restart: unless-stopped
    mem_limit: 2g
    mem_reservation: 1g
    cpus: '2'
    logging:
      driver: "json-file"
      options:
        max-size: "10m"
        max-file: "3"

  # Опционально: Prometheus для сбора метрик
  prometheus:
    image: prom/prometheus:latest
    container_name: prometheus
    ports:
      - "9090:9090"
    volumes:
      - ./prometheus/prometheus.yml:/etc/prometheus/prometheus.yml
      - prometheus-data:/prometheus
    networks:
      - stub-network
    depends_on:
      - http-stub
    restart: unless-stopped

  # Опционально: Grafana для визуализации
  grafana:
    image: grafana/grafana:latest
    container_name: grafana
    ports:
      - "3000:3000"
    environment:
      - GF_SECURITY_ADMIN_PASSWORD=admin
    volumes:
      - grafana-data:/var/lib/grafana
    networks:
      - stub-network
    depends_on:
      - prometheus
    restart: unless-stopped

networks:
  stub-network:
    driver: bridge

volumes:
  prometheus-data:
  grafana-data:
```

### prometheus/prometheus.yml

```yaml
global:
  scrape_interval: 15s
  evaluation_interval: 15s

scrape_configs:
  - job_name: 'http-stub'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['http-stub:8080']
        labels:
          application: 'http-stub'
```

### Команды Docker Compose

```bash
# Сборка и запуск в фоне
docker-compose up -d

# Сборка с пересборкой образов
docker-compose up -d --build

# Просмотр логов
docker-compose logs -f

# Просмотр логов конкретного сервиса
docker-compose logs -f http-stub

# Остановка сервисов
docker-compose down

# Остановка и удаление томов
docker-compose down -v

# Перезапуск
docker-compose restart

# Просмотр статуса
docker-compose ps

# Просмотр использования ресурсов
docker-compose top
```

### Скрипт для пересборки (rebuild.sh)

```bash
#!/bin/bash

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

echo -e "${YELLOW}=== Пересборка HTTP Stub проекта ===${NC}"

# Остановка и удаление старых контейнеров
echo -e "${YELLOW}1. Останавливаем старые контейнеры...${NC}"
docker-compose down -v

# Очистка кэша Docker
echo -e "${YELLOW}2. Очищаем кэш Docker...${NC}"
docker system prune -f

# Сборка с очисткой
echo -e "${YELLOW}3. Собираем проект с нуля...${NC}"
docker-compose build --no-cache

# Запуск
echo -e "${YELLOW}4. Запускаем контейнеры...${NC}"
docker-compose up -d

# Проверка статуса
echo -e "${YELLOW}5. Проверяем статус...${NC}"
sleep 5
docker-compose ps

# Проверка здоровья
echo -e "${YELLOW}6. Проверяем healthcheck...${NC}"
curl -s http://localhost:8080/actuator/health | jq .

echo -e "${GREEN}✅ Готово! Сервис доступен на http://localhost:8080${NC}"
echo -e "${GREEN}📊 Admin API: http://localhost:8080/api/admin/stubs${NC}"
echo -e "${GREEN}📈 Метрики: http://localhost:8080/actuator/metrics${NC}"
```

```bash
# Делаем скрипт исполняемым
chmod +x rebuild.sh

# Запускаем
./rebuild.sh
```

---

## ⚙️ Конфигурация

### application.yml

```yaml
spring:
  application:
    name: http-stub
  
  threads:
    virtual:
      enabled: true  # Включаем виртуальные потоки Java 21

server:
  port: 8080
  tomcat:
    threads:
      max: 200        # Максимальное количество потоков
      min-spare: 50   # Минимальное количество потоков в резерве
    max-connections: 10000  # Максимальное количество соединений
    accept-count: 100       # Размер очереди принятых соединений
    connection-timeout: 5000 # Таймаут соединения в мс
    max-keep-alive-requests: 100
    max-http-form-post-size: 10MB # Максимальный размер POST данных

logging:
  level:
    com.example.stub: DEBUG
    org.springframework.web: INFO
    org.springframework.core.task: INFO
    org.springframework.scheduling: INFO
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} - %msg%n"
  file:
    name: logs/application.log
    max-size: 10MB
    max-history: 7

management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus
      base-path: /actuator
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      application: http-stub
```

### Профили конфигурации

**application-dev.yml**

```yaml
spring:
  threads:
    virtual:
      enabled: false

logging:
  level:
    com.example.stub: DEBUG

server:
  tomcat:
    threads:
      max: 50
```

**application-prod.yml**

```yaml
spring:
  threads:
    virtual:
      enabled: true

logging:
  level:
    com.example.stub: WARN

server:
  tomcat:
    threads:
      max: 200
    max-connections: 20000
```

---

## 📈 Производительность

### Оптимизации

| Оптимизация | Описание | Эффект |
|-------------|----------|--------|
| **Виртуальные потоки** | Java 21 Project Loom | Эффективная обработка тысяч параллельных запросов |
| **Кэширование regex** | Кэширование скомпилированных паттернов | Быстрое сопоставление путей и query параметров |
| **Асинхронная обработка** | CompletableFuture | Неблокирующие операции |
| **Потокобезопасные коллекции** | ConcurrentHashMap | Без блокировок при конкурентном доступе |
| **Оптимизированные пулы** | Настроенные ThreadPoolExecutor | Минимизация создания потоков |

### Настройка под нагрузку

```yaml
# Для высоких нагрузок (1000+ RPS)
server:
  tomcat:
    threads:
      max: 400
      min-spare: 100
    max-connections: 20000
    accept-count: 200

# Для средних нагрузок (100-500 RPS)
server:
  tomcat:
    threads:
      max: 200
      min-spare: 50
    max-connections: 10000
    accept-count: 100
```

### Тестирование производительности

```bash
# Apache Bench с query параметрами
ab -n 10000 -c 100 "http://localhost:8080/api/users?role=admin&status=active"

# wrk с query параметрами
wrk -t10 -c200 -d30s "http://localhost:8080/api/users?role=admin&status=active"

# curl в цикле с разными query параметрами
for i in {1..1000}; do
  curl -s -o /dev/null "http://localhost:8080/api/users?role=admin&page=$i" &
done
wait
```

---
