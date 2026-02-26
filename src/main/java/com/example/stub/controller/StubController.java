package com.example.stub.controller;

import com.example.stub.model.StubConfig;
import com.example.stub.service.StubService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
public class StubController {

    private static final Logger log = LoggerFactory.getLogger(StubController.class);

    private final StubService stubService;

    public StubController(StubService stubService) {
        this.stubService = stubService;
    }

    @RequestMapping("/**")
    public CompletableFuture<ResponseEntity<String>> handleRequest(
            HttpServletRequest request,
            @RequestHeader Map<String, String> headers) {

        String path = request.getRequestURI();
        String method = request.getMethod();
        String clientId = headers.getOrDefault("x-client-id", "unknown");

        if (log.isDebugEnabled()) {
            log.debug("Received {} request to path: {}", method, path);
        }

        return CompletableFuture.supplyAsync(() -> {
            StubConfig config = stubService.findStub(path, method);

            if (config == null) {
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("No stub configured for " + method + " " + path);
            }

            // Имитация задержки
            if (config.getDelayMs() > 0) {
                try {
                    Thread.sleep(config.getDelayMs());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.error("Interrupted while delaying response", e);
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                }
            }

            // Запись статистики асинхронно
            stubService.recordRequest(clientId, path + ":" + method);

            // Извлекаем path параметры из URL
            Map<String, String> pathParams = stubService.extractPathParameters(config.getPath(), path);

            // Подставляем параметры в ответ
            String processedResponse = processResponseTemplate(config.getResponseBody(), pathParams);

            // Формирование ответа
            HttpHeaders responseHeaders = new HttpHeaders();
            Map<String, String> configHeaders = config.getHeaders();
            if (configHeaders != null && !configHeaders.isEmpty()) {
                for (Map.Entry<String, String> entry : configHeaders.entrySet()) {
                    // Тоже подставляем параметры в заголовки, если нужно
                    String processedHeaderValue = processResponseTemplate(entry.getValue(), pathParams);
                    responseHeaders.add(entry.getKey(), processedHeaderValue);
                }
            }

            responseHeaders.add("X-Stub-Id", UUID.randomUUID().toString());
            responseHeaders.add("X-Processed-By", Thread.currentThread().getName());

            return ResponseEntity
                    .status(config.getStatusCode())
                    .headers(responseHeaders)
                    .body(processedResponse);
        });
    }

    private String processResponseTemplate(String template, Map<String, String> params) {
        if (template == null || params.isEmpty()) {
            return template;
        }

        String result = template;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            // Заменяем {{paramName}} на значение параметра
            String placeholder = "{{" + entry.getKey() + "}}";
            result = result.replace(placeholder, entry.getValue());
        }
        return result;
    }
}