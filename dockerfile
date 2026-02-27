# Этап сборки с Amazon Corretto JDK
FROM maven:latest AS builder

WORKDIR /app

# Копируем pom.xml и скачиваем зависимости
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Копируем исходный код и собираем приложение
COPY src ./src
RUN mvn clean package -DskipTests

# Этап запуска с Amazon Corretto JRE
FROM amazoncorretto:21

WORKDIR /app

# Копируем собранный jar из этапа сборки
COPY --from=builder /app/target/*.jar app.jar

# Настройки JVM для оптимизации в контейнере
ENV JAVA_OPTS="-XX:+UseContainerSupport \
               -XX:MaxRAMPercentage=75.0 \
               -XX:+UseG1GC \
               -XX:+UseStringDeduplication \
               -XX:+OptimizeStringConcat \
               -XX:MaxMetaspaceSize=256m \
               -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]