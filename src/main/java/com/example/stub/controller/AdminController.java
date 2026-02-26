package com.example.stub.controller;

import com.example.stub.model.StubConfig;
import com.example.stub.service.StubService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
        String key = config.getMethod() + ":" + config.getPath();
        stubService.registerStub(key, config);
        log.info("Stub created successfully: {}", key);
        return ResponseEntity.ok("Stub created successfully: " + key);
    }

    @DeleteMapping("/{method}/{path}")
    public ResponseEntity<String> deleteStub(
            @PathVariable String method,
            @PathVariable String path) {
        String key = method + ":" + path;
        stubService.unregisterStub(key);
        log.info("Stub deleted successfully: {}", key);
        return ResponseEntity.ok("Stub deleted successfully: " + key);
    }

    @GetMapping
    public ResponseEntity<Map<String, StubConfig>> getAllStubs() {
        return ResponseEntity.ok(stubService.getAllStubs());
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = Map.of(
                "totalRequests", stubService.getTotalRequests(),
                "activeStubs", stubService.getAllStubs().size(),
                "threadInfo", Map.of(
                        "activeThreads", Thread.activeCount(),
                        "currentThread", Thread.currentThread().getName()
                )
        );
        return ResponseEntity.ok(stats);
    }

    @DeleteMapping("/clear")
    public ResponseEntity<String> clearAllStubs() {
        stubService.clearAllStubs();
        log.info("All stubs cleared successfully");
        return ResponseEntity.ok("All stubs cleared successfully");
    }
}