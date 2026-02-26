package com.example.stub.model;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StubConfig {
    private String path;
    private String method;
    private int statusCode;
    private String responseBody;
    private Map<String, String> headers;
    private long delayMs;
    private Map<String, String> conditions;
    private Map<String, Object> queryParams; // Для хранения ожидаемых query параметров
    private Map<String, String> responseTemplates; // Шаблоны ответов для разных query параметров
    private Map<String, Long> requestCount = new ConcurrentHashMap<>();

    public StubConfig() {}

    public StubConfig(String path, String method, int statusCode, String responseBody) {
        this.path = path;
        this.method = method;
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    // Геттеры и сеттеры
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public int getStatusCode() { return statusCode; }
    public void setStatusCode(int statusCode) { this.statusCode = statusCode; }

    public String getResponseBody() { return responseBody; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }

    public Map<String, String> getHeaders() { return headers; }
    public void setHeaders(Map<String, String> headers) { this.headers = headers; }

    public long getDelayMs() { return delayMs; }
    public void setDelayMs(long delayMs) { this.delayMs = delayMs; }

    public Map<String, String> getConditions() { return conditions; }
    public void setConditions(Map<String, String> conditions) { this.conditions = conditions; }

    public Map<String, Object> getQueryParams() { return queryParams; }
    public void setQueryParams(Map<String, Object> queryParams) { this.queryParams = queryParams; }

    public Map<String, String> getResponseTemplates() { return responseTemplates; }
    public void setResponseTemplates(Map<String, String> responseTemplates) { this.responseTemplates = responseTemplates; }

    public Map<String, Long> getRequestCount() { return requestCount; }
    public void setRequestCount(Map<String, Long> requestCount) { this.requestCount = requestCount; }

    public synchronized void incrementRequestCount(String clientId) {
        requestCount.merge(clientId, 1L, Long::sum);
    }

    public long getTotalRequests() {
        return requestCount.values().stream().mapToLong(Long::longValue).sum();
    }
}