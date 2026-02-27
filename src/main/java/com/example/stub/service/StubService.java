package com.example.stub.service;

import com.example.stub.model.StubConfig;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

@Service
public class StubService {

    private static final Logger log = LoggerFactory.getLogger(StubService.class);

    // Основное хранилище заглушек
    private final Map<String, StubConfig> stubs = new ConcurrentHashMap<>();

    // Индекс для быстрого поиска по методу
    private final Map<String, List<StubConfig>> methodIndex = new ConcurrentHashMap<>();

    // Кэш для скомпилированных паттернов path параметров
    private final Cache<String, PatternInfo> patternCache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(1, TimeUnit.HOURS)
            .recordStats()
            .build();

    // Кэш для скомпилированных регулярных выражений
    private final Cache<String, Pattern> regexCache = Caffeine.newBuilder()
            .maximumSize(5_000)
            .expireAfterWrite(1, TimeUnit.HOURS)
            .recordStats()
            .build();

    // Кэш для результатов поиска (path+method+queryParams -> stubKey)
    private final Cache<String, String> searchCache = Caffeine.newBuilder()
            .maximumSize(50_000)
            .expireAfterWrite(5, TimeUnit.SECONDS) // Короткое время жизни для поиска
            .build();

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

        // Обновляем индекс по методу
        methodIndex.computeIfAbsent(config.getMethod().toUpperCase(), k ->
                        Collections.synchronizedList(new ArrayList<>()))
                .add(config);

        // Инвалидируем кэш поиска
        searchCache.invalidateAll();

        log.info("Registered stub: {} - {}: {} with query params: {}",
                key, config.getMethod(), config.getPath(), config.getQueryParams());
    }

    public void unregisterStub(String key) {
        StubConfig config = stubs.remove(key);
        if (config != null) {
            // Удаляем из индекса
            List<StubConfig> methodStubs = methodIndex.get(config.getMethod().toUpperCase());
            if (methodStubs != null) {
                methodStubs.remove(config);
            }

            // Инвалидируем кэш поиска
            searchCache.invalidateAll();

            log.info("Unregistered stub: {}", key);
        }
    }

    public StubConfig findStub(String path, String method, Map<String, String> queryParams) {
        // Создаем ключ для кэша
        String cacheKey = generateCacheKey(path, method, queryParams);

        // Пытаемся найти в кэше
        String stubKey = searchCache.getIfPresent(cacheKey);
        if (stubKey != null) {
            StubConfig cached = stubs.get(stubKey);
            if (cached != null) {
                log.debug("Cache hit for: {}", cacheKey);
                return cached;
            }
        }

        // Ищем в индексе
        StubConfig found = findStubInternal(path, method, queryParams);

        // Сохраняем в кэш если нашли
        if (found != null) {
            String foundKey = found.getMethod() + ":" + found.getPath();
            searchCache.put(cacheKey, foundKey);
        }

        return found;
    }

    private String generateCacheKey(String path, String method, Map<String, String> queryParams) {
        StringBuilder sb = new StringBuilder();
        sb.append(method).append(":").append(path);

        if (queryParams != null && !queryParams.isEmpty()) {
            // Сортируем параметры для консистентности кэша
            queryParams.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> sb.append("&").append(e.getKey()).append("=").append(e.getValue()));
        }

        return sb.toString();
    }

    private StubConfig findStubInternal(String path, String method, Map<String, String> queryParams) {
        String methodKey = method.toUpperCase();
        List<StubConfig> methodStubs = methodIndex.get(methodKey);

        if (methodStubs == null || methodStubs.isEmpty()) {
            log.debug("No stubs found for method: {}", method);
            return null;
        }

        log.debug("Finding stub for path: {}, method: {}, queryParams: {}", path, method, queryParams);

        // Сначала ищем точное совпадение path (O(1))
        for (StubConfig config : methodStubs) {
            if (config.getPath().equals(path)) {
                if (matchesQueryParams(config.getQueryParams(), queryParams)) {
                    log.debug("Found exact path match: {}", config.getPath());
                    return config;
                }
            }
        }

        // Затем ищем по паттернам (требует компиляции regex)
        for (StubConfig config : methodStubs) {
            if (!config.getPath().equals(path) && matchesPath(config.getPath(), path)) {
                if (matchesQueryParams(config.getQueryParams(), queryParams)) {
                    log.debug("Found pattern path match: {} -> {}", config.getPath(), path);
                    return config;
                }
            }
        }

        log.debug("No stub found for {} {}", method, path);
        return null;
    }

    private boolean matchesPath(String pattern, String path) {
        PatternInfo info = getPatternInfo(pattern);
        boolean matches = info.pattern.matcher(path).matches();
        log.debug("Path '{}' matches pattern '{}': {}", path, pattern, matches);
        return matches;
    }

    private PatternInfo getPatternInfo(String pattern) {
        return patternCache.get(pattern, p -> {
            List<String> paramNames = new ArrayList<>();
            StringBuilder regexBuilder = new StringBuilder("^");

            String[] parts = p.split("/");
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];

                if (part.isEmpty()) {
                    continue;
                }

                if (i > 0) {
                    regexBuilder.append("/");
                }

                if (part.startsWith("{") && part.endsWith("}")) {
                    String paramName = part.substring(1, part.length() - 1);
                    paramNames.add(paramName);
                    regexBuilder.append("([^/]+)");
                } else {
                    regexBuilder.append(Pattern.quote(part));
                }
            }

            regexBuilder.append("$");
            Pattern regex = Pattern.compile(regexBuilder.toString());
            String[] paramArray = paramNames.toArray(new String[0]);

            log.debug("Created pattern info for '{}' -> regex: '{}'", pattern, regexBuilder);

            return new PatternInfo(regex, paramArray);
        });
    }

    private boolean matchesQueryParams(Map<String, Object> expectedParams, Map<String, String> actualParams) {
        if (expectedParams == null || expectedParams.isEmpty()) {
            return true;
        }

        // Быстрая проверка размера (если ожидаемых параметров больше чем реальных)
        if (actualParams.size() < expectedParams.size()) {
            log.debug("Actual params count ({}) less than expected ({})",
                    actualParams.size(), expectedParams.size());
            return false;
        }

        for (Map.Entry<String, Object> entry : expectedParams.entrySet()) {
            String paramName = entry.getKey();
            Object expectedValue = entry.getValue();
            String actualValue = actualParams.get(paramName);

            if (actualValue == null) {
                log.debug("Missing expected query parameter: {}", paramName);
                return false;
            }

            if (expectedValue instanceof String) {
                String expectedStr = (String) expectedValue;
                if (expectedStr.startsWith("regex:")) {
                    String regex = expectedStr.substring(6);
                    Pattern pattern = getRegexPattern(regex);
                    if (!pattern.matcher(actualValue).matches()) {
                        log.debug("Query parameter {} value '{}' does not match regex: {}",
                                paramName, actualValue, regex);
                        return false;
                    }
                } else if (!expectedValue.equals(actualValue)) {
                    log.debug("Query parameter {} expected '{}' but got '{}'",
                            paramName, expectedValue, actualValue);
                    return false;
                }
            }
        }

        return true;
    }

    private Pattern getRegexPattern(String regex) {
        return regexCache.get(regex, r -> {
            try {
                return Pattern.compile(r);
            } catch (Exception e) {
                log.error("Invalid regex pattern: {}", r, e);
                return Pattern.compile(".*"); // Fallback
            }
        });
    }

    public Map<String, String> extractPathParameters(String pattern, String path) {
        Map<String, String> params = new HashMap<>();
        PatternInfo info = getPatternInfo(pattern);
        java.util.regex.Matcher matcher = info.pattern.matcher(path);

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

        // Используем прямой доступ, так как шаблонов обычно немного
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
        String[] parts = condition.split("=", 2);
        if (parts.length != 2) return false;

        String paramName = parts[0];
        String expectedValues = parts[1];
        String actualValue = queryParams.get(paramName);

        if (actualValue == null) return false;

        // Быстрая проверка для простых значений
        if (expectedValues.equals(actualValue)) {
            return true;
        }

        // Проверка для списка значений (разделенных запятыми)
        if (expectedValues.contains(",")) {
            String[] values = expectedValues.split(",");
            for (String value : values) {
                if (value.trim().equals(actualValue)) {
                    return true;
                }
            }
        }

        return false;
    }

    public Map<String, StubConfig> getAllStubs() {
        return new ConcurrentHashMap<>(stubs);
    }

    public void clearAllStubs() {
        stubs.clear();
        methodIndex.clear();
        patternCache.invalidateAll();
        regexCache.invalidateAll();
        searchCache.invalidateAll();
        log.info("Cleared all stubs");
    }

    // Метод для получения статистики кэша (опционально)
    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("patternCache", Map.of(
                "size", patternCache.estimatedSize(),
                "hitRate", patternCache.stats().hitRate(),
                "missRate", patternCache.stats().missRate()
        ));

        stats.put("regexCache", Map.of(
                "size", regexCache.estimatedSize(),
                "hitRate", regexCache.stats().hitRate(),
                "missRate", regexCache.stats().missRate()
        ));

        stats.put("searchCache", Map.of(
                "size", searchCache.estimatedSize(),
                "hitRate", searchCache.stats().hitRate(),
                "missRate", searchCache.stats().missRate()
        ));

        return stats;
    }
}