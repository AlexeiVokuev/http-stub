package com.example.stub.service;

import com.example.stub.model.StubConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class StubService {

    private static final Logger log = LoggerFactory.getLogger(StubService.class);

    private final Map<String, StubConfig> stubs = new ConcurrentHashMap<>();
    private final Map<String, PatternInfo> patternCache = new ConcurrentHashMap<>();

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

    private boolean matchesQueryParams(Map<String, Object> expectedParams, Map<String, String> actualParams) {
        if (expectedParams == null || expectedParams.isEmpty()) {
            return true;
        }

        for (Map.Entry<String, Object> entry : expectedParams.entrySet()) {
            String paramName = entry.getKey();
            Object expectedValue = entry.getValue();
            String actualValue = actualParams.get(paramName);

            if (actualValue == null) {
                return false;
            }

            if (expectedValue instanceof Pattern) {
                if (!((Pattern) expectedValue).matcher(actualValue).matches()) {
                    return false;
                }
            } else if (expectedValue instanceof String) {
                String expectedStr = (String) expectedValue;
                if (expectedStr.startsWith("regex:")) {
                    Pattern pattern = Pattern.compile(expectedStr.substring(6));
                    if (!pattern.matcher(actualValue).matches()) {
                        return false;
                    }
                } else if (!expectedValue.equals(actualValue)) {
                    return false;
                }
            }
        }
        return true;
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

        for (Map.Entry<String, String> entry : config.getResponseTemplates().entrySet()) {
            String condition = entry.getKey();
            String template = entry.getValue();

            if (evaluateCondition(condition, queryParams)) {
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
            List<String> paramNames = new ArrayList<>();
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

    public Map<String, StubConfig> getAllStubs() {
        return new ConcurrentHashMap<>(stubs);
    }

    public void clearAllStubs() {
        stubs.clear();
        patternCache.clear();
        log.info("Cleared all stubs");
    }
}