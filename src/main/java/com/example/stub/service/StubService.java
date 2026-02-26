package com.example.stub.service;

import com.example.stub.model.StubConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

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
        log.info("Registered stub: {} - {}: {}", key, config.getMethod(), config.getPath());
    }

    public void unregisterStub(String key) {
        stubs.remove(key);
        log.info("Unregistered stub: {}", key);
    }

    public StubConfig findStub(String path, String method) {
        for (StubConfig config : stubs.values()) {
            if (matchesPath(config.getPath(), path) &&
                    config.getMethod().equalsIgnoreCase(method)) {
                return config;
            }
        }
        return null;
    }

    private boolean matchesPath(String pattern, String path) {
        PatternInfo info = getPatternInfo(pattern);
        return info.pattern.matcher(path).matches();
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

    private PatternInfo getPatternInfo(String pattern) {
        return patternCache.computeIfAbsent(pattern, p -> {
            // Извлекаем имена параметров из шаблона
            java.util.List<String> paramNames = new java.util.ArrayList<>();
            StringBuilder regexBuilder = new StringBuilder("^");

            String[] parts = p.split("/");
            for (String part : parts) {
                if (part.isEmpty()) continue;

                regexBuilder.append("/");

                if (part.startsWith("{") && part.endsWith("}")) {
                    // Это path параметр
                    String paramName = part.substring(1, part.length() - 1);
                    paramNames.add(paramName);
                    regexBuilder.append("([^/]+)");
                } else if (part.equals("**")) {
                    regexBuilder.append(".*");
                } else if (part.equals("*")) {
                    regexBuilder.append("[^/]*");
                } else {
                    // Обычный текст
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