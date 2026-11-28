package com.loanengine.application.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

@TestConfiguration
public class TestCacheConfig {

    @Bean
    public CacheManager testCacheManager() {
        return new ConcurrentMapCacheManager("customerById");
    }
}