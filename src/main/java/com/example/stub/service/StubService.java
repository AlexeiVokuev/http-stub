package com.example.stub.service;

import com.example.stub.model.StubConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class StubService {

    private static final Logger log = LoggerFactory.getLogger(StubService.class);

    private final Map<String, StubConfig> stubs = new ConcurrentHashMap<>();
    private final Map<String, PatternInfo> patternCache = new ConcurrentHashMap<>();
    private final AtomicLong totalRequests = new AtomicLong(0);

    private static class PatternInfo {
        final Pattern pattern;
        final String[] paramNames;

        PatternInfo(Pattern pattern, String[] paramNames) {
            this.pattern = pattern;
            this.paramNames = paramNames;
        }
    }

    public void registerStub(String key, StubConfig config) {
        stubs.put(key, config);
        log.info("Registered stub: {} - {}: {} with query params: {}",
                key, config.getMethod(), config.getPath(), config.getQueryParams());
    }

    public void unregisterStub(String key) {
        stubs.remove(key);
        log.info("Unregistered stub: {}", key);
    }

    public StubConfig findStub(String path, String method, Map<String, String> queryParams) {
        for (StubConfig config : stubs.values()) {
            if (matchesPath(config.getPath(), path) &&
                    config.getMethod().equalsIgnoreCase(method) &&
                    matchesQueryParams(config.getQueryParams(), queryParams)) {
                return config;
            }
        }
        return null;
    }

    private boolean matchesPath(String pattern, String path) {
        PatternInfo info = getPatternInfo(pattern);
        return info.pattern.matcher(path).matches();
    }

    public boolean matchesQueryParams(Map<String, Object> expectedParams, Map<String, String> actualParams) {
        if (expectedParams == null || expectedParams.isEmpty()) {
            return true; // Если ожидаемых параметров нет, любой запрос подходит
        }

        for (Map.Entry<String, Object> entry : expectedParams.entrySet()) {
            String paramName = entry.getKey();
            Object expectedValue = entry.getValue();
            String actualValue = actualParams.get(paramName);

            if (actualValue == null) {
                log.debug("Missing expected query parameter: {}", paramName);
                return false;
            }

            if (expectedValue instanceof Pattern) {
                // Регулярное выражение
                if (!((Pattern) expectedValue).matcher(actualValue).matches()) {
                    log.debug("Query parameter {} value '{}' does not match pattern {}",
                            paramName, actualValue, expectedValue);
                    return false;
                }
            } else if (expectedValue instanceof String) {
                // Точное совпадение
                if (!expectedValue.equals(actualValue)) {
                    log.debug("Query parameter {} expected '{}' but got '{}'",
                            paramName, expectedValue, actualValue);
                    return false;
                }
            }
        }
        return true;
    }

    public Map<String, String> extractPathParameters(String pattern, String path) {
        Map<String, String> params = new HashMap<>();
        PatternInfo info = getPatternInfo(pattern);
        Matcher matcher = info.pattern.matcher(path);

        if (matcher.matches() && info.paramNames.length > 0) {
            for (int i = 0; i < info.paramNames.length; i++) {
                String paramValue = matcher.group(i + 1);
                params.put(info.paramNames[i], paramValue);
            }
        }

        return params;
    }

    public String selectResponseTemplate(StubConfig config, Map<String, String> queryParams) {
        if (config.getResponseTemplates() == null || config.getResponseTemplates().isEmpty()) {
            return config.getResponseBody();
        }

        // Ищем шаблон, соответствующий query параметрам
        for (Map.Entry<String, String> entry : config.getResponseTemplates().entrySet()) {
            String condition = entry.getKey();
            String template = entry.getValue();

            if (evaluateCondition(condition, queryParams)) {
                log.debug("Selected template for condition: {}", condition);
                return template;
            }
        }

        return config.getResponseBody();
    }

    private boolean evaluateCondition(String condition, Map<String, String> queryParams) {
        // Простой формат: "param=value" или "param=value1,value2"
        String[] parts = condition.split("=", 2);
        if (parts.length != 2) return false;

        String paramName = parts[0];
        String expectedValues = parts[1];
        String actualValue = queryParams.get(paramName);

        if (actualValue == null) return false;

        // Проверяем, содержится ли actualValue в списке ожидаемых значений
        String[] values = expectedValues.split(",");
        for (String value : values) {
            if (value.trim().equals(actualValue)) {
                return true;
            }
        }

        return false;
    }

    private PatternInfo getPatternInfo(String pattern) {
        return patternCache.computeIfAbsent(pattern, p -> {
            java.util.List<String> paramNames = new java.util.ArrayList<>();
            StringBuilder regexBuilder = new StringBuilder("^");

            String[] parts = p.split("/");
            for (String part : parts) {
                if (part.isEmpty()) continue;

                regexBuilder.append("/");

                if (part.startsWith("{") && part.endsWith("}")) {
                    String paramName = part.substring(1, part.length() - 1);
                    paramNames.add(paramName);
                    regexBuilder.append("([^/]+)");
                } else if (part.equals("**")) {
                    regexBuilder.append(".*");
                } else if (part.equals("*")) {
                    regexBuilder.append("[^/]*");
                } else {
                    regexBuilder.append(Pattern.quote(part));
                }
            }

            regexBuilder.append("$");
            Pattern regex = Pattern.compile(regexBuilder.toString());
            String[] paramArray = paramNames.toArray(new String[0]);

            return new PatternInfo(regex, paramArray);
        });
    }

    @Async("asyncTaskExecutor")
    public void recordRequest(String clientId, String stubKey) {
        totalRequests.incrementAndGet();
        StubConfig config = stubs.get(stubKey);
        if (config != null) {
            config.incrementRequestCount(clientId);
        }
    }

    public Map<String, StubConfig> getAllStubs() {
        return new ConcurrentHashMap<>(stubs);
    }

    public long getTotalRequests() {
        return totalRequests.get();
    }

    public void clearAllStubs() {
        stubs.clear();
        patternCache.clear();
        totalRequests.set(0);
        log.info("Cleared all stubs");
    }
}