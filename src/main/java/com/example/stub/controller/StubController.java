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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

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
            @RequestHeader Map<String, String> headers,
            @RequestParam Map<String, String> queryParams) {

        String path = request.getRequestURI();
        String method = request.getMethod();

        // Пропускаем admin запросы
        if (path.startsWith("/api/admin/")) {
            return CompletableFuture.completedFuture(
                    ResponseEntity.status(HttpStatus.NOT_FOUND).build()
            );
        }

        String queryString = request.getQueryString();

        if (log.isDebugEnabled()) {
            log.debug("Received {} request to path: {} with query: {}",
                    method, path, queryString);
        }

        return CompletableFuture.supplyAsync(() -> {
            // Поиск заглушки с учетом query параметров
            StubConfig config = stubService.findStub(path, method, queryParams);

            if (config == null) {
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("No stub configured for " + method + " " + path +
                                (queryString != null ? "?" + queryString : ""));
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

            // Извлекаем path параметры
            Map<String, String> pathParams = stubService.extractPathParameters(config.getPath(), path);

            // Выбираем подходящий шаблон ответа на основе query параметров
            String selectedTemplate = stubService.selectResponseTemplate(config, queryParams);

            // Объединяем все параметры для подстановки
            Map<String, String> allParams = new HashMap<>();
            allParams.putAll(pathParams);
            allParams.putAll(queryParams);

            // Подставляем параметры в ответ
            String processedResponse = processResponseTemplate(selectedTemplate, allParams);

            // Формирование ответа
            HttpHeaders responseHeaders = new HttpHeaders();
            Map<String, String> configHeaders = config.getHeaders();
            if (configHeaders != null && !configHeaders.isEmpty()) {
                for (Map.Entry<String, String> entry : configHeaders.entrySet()) {
                    String processedHeaderValue = processResponseTemplate(entry.getValue(), allParams);
                    responseHeaders.add(entry.getKey(), processedHeaderValue);
                }
            }

            responseHeaders.add("X-Stub-Id", UUID.randomUUID().toString());
            responseHeaders.add("X-Processed-By", Thread.currentThread().getName());

            log.info("Processed request for stub: {}", config.getPath());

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
            String placeholder = "{{" + entry.getKey() + "}}";
            String value = entry.getValue() != null ? entry.getValue() : "";
            result = result.replace(placeholder, value);
        }
        return result;
    }
}