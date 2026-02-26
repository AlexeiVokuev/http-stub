package com.example.stub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StubApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void testConcurrentRequests() throws InterruptedException {
        // Создаем заглушку
        Map<String, Object> stubConfig = Map.of(
                "path", "/test",
                "method", "GET",
                "statusCode", 200,
                "responseBody", "Hello from stub!",
                "delayMs", 100
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(stubConfig, headers);

        // Регистрируем заглушку
        restTemplate.postForEntity("/api/admin/stubs", request, String.class);

        // Тестируем многопоточность
        int threadCount = 100;
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        try (ExecutorService executor = Executors.newFixedThreadPool(20)) {
            for (int i = 0; i < threadCount; i++) {
                executor.submit(() -> {
                    try {
                        ResponseEntity<String> response = restTemplate.getForEntity("/test", String.class);
                        if (response.getStatusCode() == HttpStatus.OK) {
                            successCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        System.err.println("Error: " + e.getMessage());
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
            System.out.println("Success rate: " + successCount.get() + "/" + threadCount);
        }
    }
}