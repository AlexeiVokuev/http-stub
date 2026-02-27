package com.example.stub.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager(
                "patternCache", "regexCache", "stubCache"
        );

        cacheManager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(10000)           // Максимальное количество элементов
                .expireAfterAccess(1, TimeUnit.HOURS)  // Истекает через час после последнего доступа
                .recordStats()                 // Сбор статистики
                .initialCapacity(1000));       // Начальная емкость

        return cacheManager;
    }
}