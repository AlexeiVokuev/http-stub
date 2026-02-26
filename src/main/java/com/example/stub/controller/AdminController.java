package com.example.stub.controller;

import com.example.stub.model.StubConfig;
import com.example.stub.service.StubService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/stubs")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final StubService stubService;

    public AdminController(StubService stubService) {
        this.stubService = stubService;
    }

    @PostMapping
    public ResponseEntity<String> createStub(@RequestBody StubConfig config) {
        String key = config.getMethod() + ":" + config.getPath() + "?" + buildQueryKey(config.getQueryParams());
        stubService.registerStub(key, config);
        log.info("Stub created successfully: {}", key);
        return ResponseEntity.ok("Stub created successfully: " + key);
    }

    private String buildQueryKey(Map<String, Object> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        queryParams.forEach((k, v) -> sb.append(k).append("=").append(v).append("&"));
        return sb.toString();
    }

    @PostMapping("/with-query")
    public ResponseEntity<String> createStubWithQuery(
            @RequestBody StubConfig config,
            @RequestParam Map<String, String> queryParams) {
        config.setQueryParams(new HashMap<>(queryParams));
        String key = config.getMethod() + ":" + config.getPath() + "?" + queryParams;
        stubService.registerStub(key, config);
        return ResponseEntity.ok("Stub with query created: " + key);
    }

    @GetMapping("/search")
    public ResponseEntity<Map<String, StubConfig>> findStubsByQuery(
            @RequestParam Map<String, String> queryParams) {
        Map<String, StubConfig> result = new HashMap<>();
        for (Map.Entry<String, StubConfig> entry : stubService.getAllStubs().entrySet()) {
            StubConfig config = entry.getValue();
            if (stubService.matchesQueryParams(config.getQueryParams(), queryParams)) {
                result.put(entry.getKey(), config);
            }
        }
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/by-query")
    public ResponseEntity<String> deleteStubsByQuery(@RequestParam Map<String, String> queryParams) {
        int count = 0;
        for (Map.Entry<String, StubConfig> entry : stubService.getAllStubs().entrySet()) {
            StubConfig config = entry.getValue();
            if (stubService.matchesQueryParams(config.getQueryParams(), queryParams)) {
                stubService.unregisterStub(entry.getKey());
                count++;
            }
        }
        return ResponseEntity.ok("Deleted " + count + " stubs with matching query params");
    }
}