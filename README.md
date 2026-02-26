# HTTP Stub Application

Высокопроизводительное приложение-заглушка (stub) для тестирования и разработки с поддержкой динамических параметров пути и query параметров.

---

## 📋 Содержание

- [Особенности](#-особенности)
- [Быстрый старт](#-быстрый-старт)
- [API для управления заглушками](#-api-для-управления-заглушками)
- [Параметры создания заглушки](#-параметры-создания-заглушки)
- [Примеры использования](#-примеры-использования)
- [Динамические параметры](#-динамические-параметры)
- [Мониторинг](#-мониторинг)
- [Docker](#-docker)

---

## ✨ Особенности

- 🚀 **Высокая производительность** - оптимизировано для тысяч параллельных запросов
- 🔄 **Динамические параметры пути** - подстановка path параметров в ответ (`{{id}}`, `{{userId}}`)
- 🔍 **Query параметры** - фильтрация, пагинация, сортировка через query string
- 🎯 **Условные ответы** - разные ответы в зависимости от query параметров
- ⚡ **Асинхронная обработка** - неблокирующие операции
- 📊 **Мониторинг** - встроенные метрики через Spring Actuator
- ⏱️ **Имитация задержек** - настройка времени ответа для тестирования таймаутов
- 🐳 **Docker-ready** - готов к контейнеризации

---

## 🚀 Быстрый старт

### Локальный запуск

```bash
# Собрать проект
mvn clean package

# Запустить
java -jar target/http-stub-1.0.0.jar
Запуск через Docker
bash
# Собрать образ
docker build -t http-stub .

# Запустить контейнер
docker run -p 8080:8080 http-stub
```
---

## 📚 API для управления заглушками

| Метод | Эндпоинт | Описание |
|-------|----------|----------|
| `POST` | `/api/admin/stubs` | Создать новую заглушку |
| `GET` | `/api/admin/stubs` | Получить список всех заглушек |
| `DELETE` | `/api/admin/stubs/{method}/{path}` | Удалить конкретную заглушку |
| `DELETE` | `/api/admin/stubs/clear` | Удалить все заглушки |


## 📝 Параметры создания заглушки

При создании заглушки через `POST /api/admin/stubs` можно использовать следующие параметры:

| Параметр | Тип | Обязательный | Описание | Пример |
|----------|-----|--------------|----------|--------|
| `path` | string | **Да** | URL путь. Поддерживает динамические параметры в `{}`, wildcard `*` и `**` | `"/api/users/{id}"`, `"/api/*/status"` |
| `method` | string | **Да** | HTTP метод | `"GET"`, `"POST"`, `"PUT"`, `"DELETE"` |
| `statusCode` | int | **Да** | HTTP статус код ответа | `200`, `201`, `400`, `404`, `500` |
| `responseBody` | string | **Да** | Тело ответа. Поддерживает подстановку параметров через `{{param}}` | `"{\"id\": {{id}}}"` |
| `headers` | object | Нет | Заголовки ответа. Поддерживают подстановку параметров | `{"Content-Type": "application/json"}` |
| `delayMs` | int | Нет | Задержка перед отправкой ответа (в миллисекундах) | `1000` (1 секунда) |
| `queryParams` | object | Нет | Ожидаемые query параметры. Запрос будет обработан только если они совпадают. Поддерживает регулярные выражения с префиксом `regex:` | `{"role": "admin"}`, `{"page": "regex:\\\\d+"}` |
| `responseTemplates` | object | Нет | Условные шаблоны ответов. Ключ - условие вида `param=value`, значение - тело ответа | `{"format=json": "{\"data\": \"json\"}"}` |

## 💡 Примеры использования

### 1. Базовая заглушка с текстовым ответом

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
### 3. XML ответ
**Создание заглушки с XML ответом:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/data.xml",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "<?xml version=\"1.0\" encoding=\"UTF-8\"?><root><message>Hello from stub</message><status>success</status></root>",
    "headers": {
      "Content-Type": "application/xml"
    }
  }'
```
**Тестирование:**

```bash
curl http://localhost:8080/api/data.xml
xml
<?xml version="1.0" encoding="UTF-8"?>
<root>
  <message>Hello from stub</message>
  <status>success</status>
</root>
```

**XML с динамическими параметрами:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/users/{id}/profile.xml",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "<?xml version=\"1.0\" encoding=\"UTF-8\"?><user><id>{{id}}</id><name>User {{id}}</name><email>user{{id}}@example.com</email></user>",
    "headers": {
      "Content-Type": "application/xml"
    }
  }'
```
**Тестирование с разными ID:**

```bash
curl http://localhost:8080/api/users/123/profile.xml
```
```xml
<?xml version="1.0" encoding="UTF-8"?>
<user>
  <id>123</id>
  <name>User 123</name>
  <email>user123@example.com</email>
</user>
```
```bash
curl http://localhost:8080/api/users/456/profile.xml
```
```xml
<?xml version="1.0" encoding="UTF-8"?>
<user>
  <id>456</id>
  <name>User 456</name>
  <email>user456@example.com</email>
</user>
```
### 4. Подстановка параметров из query string в ответ
**Создание заглушки с подстановкой query параметров:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/search",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"query\": \"{{q}}\", \"page\": {{page}}, \"limit\": {{limit}}, \"sort\": \"{{sort}}\", \"results\": []}",
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```
**Тестирование с разными query параметрами:**

```bash
curl "http://localhost:8080/api/search?q=laptop&page=2&limit=20&sort=price"
```
```json
{
  "query": "laptop",
  "page": 2,
  "limit": 20,
  "sort": "price",
  "results": []
}
```
**Более сложный пример с вложенными объектами:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/products",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"pagination\": {\"page\": {{page}}, \"limit\": {{limit}}}, \"filters\": {\"category\": \"{{category}}\", \"inStock\": {{inStock}}}, \"sort\": {\"field\": \"{{sort}}\", \"order\": \"{{order}}\"}, \"products\": []}",
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```
```bash
curl "http://localhost:8080/api/products?page=1&limit=10&category=electronics&inStock=true&sort=price&order=desc"
```
```json
{
  "pagination": {
    "page": 1,
    "limit": 10
  },
  "filters": {
    "category": "electronics",
    "inStock": true
  },
  "sort": {
    "field": "price",
    "order": "desc"
  },
  "products": []
}
```
### 5. Комбинация path и query параметров
**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/users/{userId}/orders",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"userId\": {{userId}}, \"status\": \"{{status}}\", \"page\": {{page}}, \"limit\": {{limit}}, \"orders\": []}",
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```
**Тестирование:**

```bash
curl "http://localhost:8080/api/users/123/orders?status=pending&page=2&limit=10"
```
```json
{
  "userId": 123,
  "status": "pending",
  "page": 2,
  "limit": 10,
  "orders": []
}
```
### 6. Разные ответы для разных query параметров (responseTemplates)
**Создание заглушки с условными ответами:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/data",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"message\": \"Default response\"}",
    "responseTemplates": {
      "format=json": "{\"data\": \"JSON format\", \"format\": \"json\", \"timestamp\": \"{{timestamp}}\"}",
      "format=xml": "<?xml version=\"1.0\"?><response><data>XML format</data><format>xml</format></response>",
      "format=html": "<html><body><h1>HTML format</h1></body></html>",
      "limit=10": "{\"items\": [1,2,3,4,5,6,7,8,9,10], \"total\": 10}",
      "limit=100": "{\"items\": [1,2,3,4,5], \"total\": 100, \"message\": \"Showing first 5 of 100\"}"
    },
    "headers": {
      "Content-Type": "application/json"
    }
  }'
```  
**Тестирование разных форматов:**

```bash
# JSON формат
curl "http://localhost:8080/api/data?format=json&timestamp=2026-02-26"
```
```json
{
  "data": "JSON format",
  "format": "json",
  "timestamp": "2026-02-26"
}
```
```bash
# XML формат
curl "http://localhost:8080/api/data?format=xml"
```
```xml
<?xml version="1.0"?>
<response>
  <data>XML format</data>
  <format>xml</format>
</response>
```
```bash
# HTML формат
curl "http://localhost:8080/api/data?format=html"
```
```html
<html>
  <body>
    <h1>HTML format</h1>
  </body>
</html>
```
```bash
# Разные лимиты
curl "http://localhost:8080/api/data?limit=10"
```
```json
{
  "items": [1, 2, 3, 4, 5, 6, 7, 8, 9, 10],
  "total": 10
}
```
```bash
curl "http://localhost:8080/api/data?limit=100"
```
```json
{
  "items": [1, 2, 3, 4, 5],
  "total": 100,
  "message": "Showing first 5 of 100"
}
```
**Комбинация условий (первое подходящее условие):**

```bash
# Сработает условие format=json (имеет приоритет перед limit=10)
curl "http://localhost:8080/api/data?format=json&limit=10"
```
```json
{
  "data": "JSON format",
  "format": "json",
  "timestamp": "null"
}
```
### 7. Заглушка с query параметрами (валидация)
**Создание заглушки с обязательными query параметрами:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/products",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"category\": \"{{category}}\", \"products\": []}",
    "queryParams": {
      "category": "electronics",
      "inStock": "true",
      "priceFrom": "100",
      "priceTo": "1000"
    }
  }'
```
**Тестирование:**

```bash
# Правильный запрос - все параметры совпадают
curl "http://localhost:8080/api/products?category=electronics&inStock=true&priceFrom=100&priceTo=1000"
```
```json
{
  "category": "electronics",
  "products": []
}
```
```bash
# Неправильный запрос - не все параметры совпадают (вернет 404)
curl "http://localhost:8080/api/products?category=electronics&inStock=true&priceFrom=100"
# Ответ: No stub configured for GET /api/products?category=electronics&inStock=true&priceFrom=100
```
### 8. Регулярные выражения в query параметрах
**Создание заглушки с валидацией через regex:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/validate",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"valid\": true, \"email\": \"{{email}}\", \"phone\": \"{{phone}}\"}",
    "queryParams": {
      "email": "regex:^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$",
      "phone": "regex:^\\+?[0-9]{10,15}$",
      "age": "regex:^(1[8-9]|[2-9][0-9]|1[0-4][0-9]|150)$"
    }
  }'
```
**Тестирование:**

```bash
# Валидные параметры
curl "http://localhost:8080/api/validate?email=user@example.com&phone=+1234567890&age=25"
json
{
  "valid": true,
  "email": "user@example.com",
  "phone": "+1234567890"
}
```
```bash
# Невалидные параметры (email неправильный) - вернет 404
curl "http://localhost:8080/api/validate?email=invalid-email&phone=+1234567890&age=25"

# Невалидные параметры (возраст меньше 18) - вернет 404
curl "http://localhost:8080/api/validate?email=user@example.com&phone=+1234567890&age=15"
```
### 9. Пагинация с подстановкой параметров
**Создание заглушки для пагинации:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/items",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"page\": {{page}}, \"limit\": {{limit}}, \"total\": 100, \"items\": [], \"hasNext\": {{hasNext}}, \"hasPrev\": {{hasPrev}}}",
    "queryParams": {
      "page": "regex:\\d+",
      "limit": "regex:\\d+"
    }
  }'
```  
**Тестирование:**

```bash
# Первая страница
curl "http://localhost:8080/api/items?page=1&limit=10"
```
```json
{
  "page": 1,
  "limit": 10,
  "total": 100,
  "items": [],
  "hasNext": true,
  "hasPrev": false
}
```
```bash
# Последняя страница
curl "http://localhost:8080/api/items?page=10&limit=10"
```
```json
{
  "page": 10,
  "limit": 10,
  "total": 100,
  "items": [],
  "hasNext": false,
  "hasPrev": true
}
```
### 10. Сортировка с подстановкой параметров
**Создание заглушки для сортировки:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/products",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"sort\": {\"field\": \"{{sort}}\", \"order\": \"{{order}}\"}, \"products\": []}",
    "queryParams": {
      "sort": "regex:name|price|rating|date",
      "order": "regex:asc|desc"
    }
  }'
```
**Тестирование:**

```bash
curl "http://localhost:8080/api/products?sort=price&order=desc"
```
```json
{
  "sort": {
    "field": "price",
    "order": "desc"
  },
  "products": []
}
```
```bash
curl "http://localhost:8080/api/products?sort=name&order=asc"
```
```json
{
  "sort": {
    "field": "name",
    "order": "asc"
  },
  "products": []
}
```
### 11. Фильтрация по диапазону
**Создание заглушки для фильтрации по цене:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/products",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"filters\": {\"minPrice\": {{minPrice}}, \"maxPrice\": {{maxPrice}}, \"category\": \"{{category}}\"}, \"products\": []}",
    "queryParams": {
      "minPrice": "regex:\\d+",
      "maxPrice": "regex:\\d+",
      "category": "regex:electronics|books|clothing"
    }
  }'
```  
**Тестирование:**

```bash
curl "http://localhost:8080/api/products?minPrice=100&maxPrice=500&category=electronics"
```
```json
{
  "filters": {
    "minPrice": 100,
    "maxPrice": 500,
    "category": "electronics"
  },
  "products": []
}
```
### 12. Заглушка с ошибкой и кастомным сообщением
**Создание:**

```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/error/{code}",
    "method": "GET",
    "statusCode": "{{code}}",
    "responseBody": "{\"error\": \"Error {{code}}\", \"message\": \"{{message}}\", \"timestamp\": \"{{timestamp}}\"}",
    "queryParams": {
      "message": "regex:.+",
      "timestamp": "regex:\\d{4}-\\d{2}-\\d{2}"
    }
  }'
```  
**Тестирование:**

```bash
curl "http://localhost:8080/api/error/404?message=User+not+found&timestamp=2026-02-26"
```
```json
{
  "error": "Error 404",
  "message": "User not found",
  "timestamp": "2026-02-26"
}
```
```bash
curl "http://localhost:8080/api/error/500?message=Internal+server+error&timestamp=2026-02-26"
```
```json
{
  "error": "Error 500",
  "message": "Internal server error",
  "timestamp": "2026-02-26"
}
```
### 13. Полный пример со всеми параметрами
```bash
curl -X POST http://localhost:8080/api/admin/stubs \
  -H "Content-Type: application/json" \
  -d '{
    "path": "/api/v{version}/users/{userId}/orders/{orderId}",
    "method": "GET",
    "statusCode": 200,
    "responseBody": "{\"version\": {{version}}, \"userId\": {{userId}}, \"orderId\": {{orderId}}, \"status\": \"{{status}}\", \"details\": {\"include\": \"{{include}}\"}, \"format\": \"{{format}}\"}",
    "headers": {
      "Content-Type": "application/json",
      "X-API-Version": "{{version}}",
      "X-Order-Info": "user-{{userId}}-order-{{orderId}}"
    },
    "delayMs": 500,
    "queryParams": {
      "status": "regex:pending|completed|cancelled",
      "include": "regex:items|total|both",
      "format": "regex:json|xml"
    },
    "responseTemplates": {
      "format=json": "{\"version\": {{version}}, \"userId\": {{userId}}, \"orderId\": {{orderId}}, \"status\": \"{{status}}\", \"data\": {}}",
      "format=xml": "<?xml version=\"1.0\"?><order><version>{{version}}</version><userId>{{userId}}</userId><orderId>{{orderId}}</orderId><status>{{status}}</status></order>"
    }
  }'
```
**Тестирование:**

```bash
curl "http://localhost:8080/api/v2/users/123/orders/456?status=pending&include=items&format=json"
```
```json
{
  "version": 2,
  "userId": 123,
  "orderId": 456,
  "status": "pending",
  "data": {}
}
```
## 🔄 Динамические параметры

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

### Подстановка в ответ

```json
{
  "id": {{id}},
  "userId": {{userId}},
  "postId": {{postId}},
  "query": "{{q}}",
  "page": {{page}},
  "message": "Hello user {{userId}}, this is post {{postId}}",
  "links": {
    "self": "/api/users/{{userId}}/posts/{{postId}}",
    "user": "/api/users/{{userId}}"
  }
}
```
### Подстановка в заголовки
```json
{
  "headers": {
    "X-User-ID": "{{userId}}",
    "X-Post-ID": "{{postId}}",
    "Location": "/api/users/{{userId}}/posts/{{postId}}"
  }
}
```
## 📊 Мониторинг
```bash
# Health check
curl http://localhost:8080/actuator/health

# Все метрики
curl http://localhost:8080/actuator/metrics

# HTTP запросы
curl http://localhost:8080/actuator/metrics/http.server.requests

# Потоки JVM
curl http://localhost:8080/actuator/metrics/jvm.threads.live

# Память
curl http://localhost:8080/actuator/metrics/jvm.memory.used

# Prometheus метрики
curl http://localhost:8080/actuator/prometheus
```

## 🐳 Docker
### Dockerfile
```dockerfile
FROM maven:3.9.9-amazoncorretto-21 AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM amazoncorretto:21-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Docker Compose
```yaml
version: '3.8'
services:
  http-stub:
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
    restart: unless-stopped
```
### Команды Docker
```bash
# Сборка образа
docker build -t http-stub .

# Запуск контейнера
docker run -p 8080:8080 http-stub

# Запуск через compose
docker-compose up -d

# Просмотр логов
docker-compose logs -f
```

### Сделано с ❤️ для тестирования и разработки
