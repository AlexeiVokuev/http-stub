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

    @GetMapping
    public ResponseEntity<Map<String, StubConfig>> getAllStubs() {
        return ResponseEntity.ok(stubService.getAllStubs());
    }

    @DeleteMapping("/{method}/{path}")
    public ResponseEntity<String> deleteStub(
            @PathVariable String method,
            @PathVariable String path) {
        String key = method + ":" + path;
        stubService.unregisterStub(key);
        return ResponseEntity.ok("Stub deleted successfully: " + key);
    }

    @DeleteMapping("/clear")
    public ResponseEntity<String> clearAllStubs() {
        stubService.clearAllStubs();
        return ResponseEntity.ok("All stubs cleared successfully");
    }
}