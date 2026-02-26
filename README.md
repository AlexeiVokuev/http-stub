# HTTP Stub Application

Высокопроизводительное приложение-заглушка (stub) для тестирования и разработки, оптимизированное для многопоточной работы с поддержкой динамических параметров пути.

---

## 📋 Содержание

- [Особенности](#-особенности)
- [Технологии](#-технологии)
- [Быстрый старт](#-быстрый-старт)
- [API Reference](#-api-reference)
- [Примеры использования](#-примеры-использования)
- [Динамические параметры пути](#-динамические-параметры-пути)
- [Мониторинг и метрики](#-мониторинг-и-метрики)
- [Docker](#-docker)
- [Docker Compose](#-docker-compose)
- [Конфигурация](#-конфигурация)
- [Производительность](#-производительность)
- [Устранение неполадок](#-устранение-неполадок)
- [Полезные команды](#-полезные-команды)
- [Дополнительные ресурсы](#-дополнительные-ресурсы)
- [Лицензия](#-лицензия)
- [Вклад в проект](#-вклад-в-проект)

---

## ✨ Особенности

| | Особенность | Описание |
|---|-------------|----------|
| 🚀 | **Высокая производительность** | Оптимизировано для тысяч параллельных запросов |
| 🔄 | **Динамические параметры** | Подстановка path параметров в ответ (`{{id}}`, `{{userId}}`) |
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
  "delayMs": 100
}
```

#### Получить все заглушки

```http
GET /api/admin/stubs
```

**Пример ответа:**

```json
{
  "GET:/api/users/{id}": {
    "path": "/api/users/{id}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"id\": {{id}}, \"name\": \"User {{id}}\"}",
    "headers": {
      "Content-Type": "application/json"
    },
    "delayMs": 0,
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

### 4. Заглушка с несколькими параметрами

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/users/{userId}/posts/{postId}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"postId\": {{postId}}, \"userId\": {{userId}}, \"title\": \"Post from user {{userId}}\", \"content\": \"Content of post {{postId}}\", \"links\": {\"self\": \"/api/users/{{userId}}/posts/{{postId}}\", \"user\": \"/api/users/{{userId}}\"}}",
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```

**Тестирование:**

```bash
curl http://localhost:8080/api/users/123/posts/456 | jq .
```

```json
{
  "postId": 456,
  "userId": 123,
  "title": "Post from user 123",
  "content": "Content of post 456",
  "links": {
    "self": "/api/users/123/posts/456",
    "user": "/api/users/123"
  }
}
```

### 5. Заглушка с задержкой

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/slow",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"message\": \"This response was delayed\"}",
    "delayMs": 3000
  }'
```

**Тестирование:**

```bash
time curl http://localhost:8080/api/slow
```

```
{"message": "This response was delayed"}

real    0m3.015s
user    0m0.005s
sys     0m0.007s
```

### 6. Заглушка с ошибкой

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/error",
    "method": "GET",
    "statusCode": 500,
    "responseBody": "{\"error\": \"Internal Server Error\", \"message\": \"Something went wrong\"}",
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```

**Тестирование:**

```bash
curl -v http://localhost:8080/api/error
```

### 7. Заглушка с wildcard (*)

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/*/status",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"status\": \"OK\", \"service\": \"{{wildcard}}\"}",
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```

**Тестирование:**

```bash
curl http://localhost:8080/api/users/status
curl http://localhost:8080/api/orders/status
curl http://localhost:8080/api/payments/status
```

### 8. Разные HTTP методы (CRUD)

**Создание заглушек:**

```bash
# GET
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/items/{id}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"id\": {{id}}, \"action\": \"retrieved\"}"
  }'

# POST
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/items/{id}",
    "method": "POST",
    "statusCode": 201,
    "responseBody": "{\"id\": {{id}}, \"action\": \"created\"}"
  }'

# PUT
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/items/{id}",
    "method": "PUT",
    "statusCode": 200,
    "responseBody": "{\"id\": {{id}}, \"action\": \"updated\"}"
  }'

# DELETE
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/items/{id}",
    "method": "DELETE",
    "statusCode": 204,
    "responseBody": ""
  }'
```

**Тестирование:**

```bash
curl http://localhost:8080/api/items/123
curl -X POST http://localhost:8080/api/items/123
curl -X PUT http://localhost:8080/api/items/123
curl -X DELETE http://localhost:8080/api/items/123 -v
```

### 9. XML ответ

**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/xml/{id}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "<?xml version=\"1.0\" encoding=\"UTF-8\"?><response><id>{{id}}</id><message>Hello from {{id}}</message></response>",
    "headers": {
      "Content-Type": "application/xml"
    }
  }'
```

**Тестирование:**

```bash
curl http://localhost:8080/api/xml/999
```

```xml
<?xml version="1.0" encoding="UTF-8"?>
<response>
  <id>999</id>
  <message>Hello from 999</message>
</response>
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
| `/api/{category}/{id}/details` | `/api/books/42/details` | `{category: "books", id: 42}` |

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
  },
  "metadata": {
    "timestamp": "2026-01-01T12:00:00Z",
    "requestId": "{{requestId}}"
  }
}
```

### Использование в заголовках

```json
{
  "headers": {
    "X-User-ID": "{{userId}}",
    "X-Post-ID": "{{postId}}",
    "Location": "/api/users/{{userId}}/posts/{{postId}}"
  }
}
```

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

# HTTP запросы
curl http://localhost:8080/actuator/metrics/http.server.requests | jq .

# Потоки JVM
curl http://localhost:8080/actuator/metrics/jvm.threads.live

# Память
curl http://localhost:8080/actuator/metrics/jvm.memory.used
```

### Prometheus метрики

```bash
curl http://localhost:8080/actuator/prometheus
```

### Статистика заглушек

```bash
curl http://localhost:8080/api/admin/stubs/stats | jq .
```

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
| **Кэширование regex** | Кэширование скомпилированных паттернов | Быстрое сопоставление путей |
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
# Apache Bench
ab -n 10000 -c 100 http://localhost:8080/api/users/123

# wrk
wrk -t10 -c200 -d30s http://localhost:8080/api/users/123

# curl в цикле
for i in {1..1000}; do
  curl -s -o /dev/null http://localhost:8080/api/users/$i &
done
wait
```

---

## 🔧 Устранение неполадок

### Проблема: 404 Not Found

**Решение:** Проверьте, что заглушка создана с правильным методом и путем

```bash
# Проверить все заглушки
curl http://localhost:8080/api/admin/stubs | jq .

# Проверить конкретный путь
curl -I http://localhost:8080/api/users/123
```

### Проблема: Медленные ответы

**Решение:** Проверьте настройки пула потоков и задержки

```bash
# Проверить активные потоки
curl http://localhost:8080/actuator/metrics/jvm.threads.live

# Проверить задержки в заглушках
curl http://localhost:8080/api/admin/stubs | jq '.[] | {path: .path, delayMs: .delayMs}'

# Проверить метрики HTTP
curl http://localhost:8080/actuator/metrics/http.server.requests
```

### Проблема: Не подставляются параметры

**Решение:** Проверьте синтаксис - одинарные `{}` в пути, двойные `{{}}` в ответе

```bash
# Правильно:
# path: "/api/users/{id}"
# responseBody: "{\"id\": {{id}}}"

# Неправильно:
# path: "/api/users/{{id}}"  # ❌
# responseBody: "{\"id\": {id}}"  # ❌
```

### Проблема: Docker не собирается

**Решение:** Очистите кэш и пересоберите

```bash
# Остановить и удалить всё
docker-compose down -v

# Очистить кэш Docker
docker system prune -a

# Пересобрать без кэша
docker-compose build --no-cache

# Запустить
docker-compose up -d
```

### Проблема: OutOfMemoryError

**Решение:** Увеличьте лимиты памяти в Docker

```yaml
# В docker-compose.yml
services:
  http-stub:
    mem_limit: 4g
    environment:
      - JAVA_OPTS=-XX:+UseContainerSupport -XX:MaxRAMPercentage=80.0
```

```bash
# При запуске через docker
docker run -m 4g -p 8080:8080 http-stub
```

### Проблема: Конфликт портов

**Решение:** Измените порт в docker-compose.yml

```yaml
ports:
  - "8081:8080"  # Хост:контейнер
```

---

## 📝 Полезные команды

### Быстрые алиасы для .bashrc

```bash
alias stub-up='docker-compose up -d'
alias stub-down='docker-compose down'
alias stub-rebuild='docker-compose up -d --build'
alias stub-logs='docker-compose logs -f'
alias stub-restart='docker-compose restart'
alias stub-clean='docker-compose down -v && docker-compose build --no-cache && docker-compose up -d'
alias stub-status='docker-compose ps'
alias stub-test='curl -s http://localhost:8080/actuator/health | jq .'
alias stub-stats='curl -s http://localhost:8080/api/admin/stubs/stats | jq .'
```

### Полный цикл разработки

```bash
# 1. Очистить и пересобрать
./rebuild.sh

# 2. Создать тестовую заглушку
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/test/{id}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"id\": {{id}}, \"message\": \"OK\"}"
  }'

# 3. Протестировать
curl http://localhost:8080/api/test/42

# 4. Проверить логи
docker-compose logs -f --tail=50

# 5. Проверить метрики
curl http://localhost:8080/actuator/metrics/http.server.requests | jq .

# 6. Очистить после тестов
curl -X DELETE http://localhost:8080/api/admin/stubs/clear
```

---

## 📚 Дополнительные ресурсы

- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Amazon Corretto](https://docs.aws.amazon.com/corretto/)
- [Docker Documentation](https://docs.docker.com/)
- [Prometheus Documentation](https://prometheus.io/docs/)
- [Grafana Documentation](https://grafana.com/docs/)

---

## 📝 Лицензия

MIT License

Copyright (c) 2026 HTTP Stub Application

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

---

## 🤝 Вклад в проект

1. Fork репозитория
2. Создайте ветку для фичи (`git checkout -b feature/amazing-feature`)
3. Commit изменений (`git commit -m 'Add some amazing feature'`)
4. Push в ветку (`git push origin feature/amazing-feature`)
5. Создайте Pull Request

### Правила внесения изменений

- Следуйте существующему стилю кода
- Добавляйте тесты для новых функций
- Обновляйте документацию при необходимости
- Проверяйте, что все тесты проходят
- Используйте понятные сообщения коммитов

---

**Сделано с ❤️ для тестирования и разработки**