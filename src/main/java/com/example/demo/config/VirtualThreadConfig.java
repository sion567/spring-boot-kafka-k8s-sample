package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

@Configuration
public class VirtualThreadConfig {
    @Bean
    public Executor virtualThreadExecutor() {
        ThreadFactory factory = Thread.ofVirtual()
                .name("order-retry-vt-", 0)
                .factory();

        // 這樣你每次 runAsync 的時候，日誌裡的線程名就會是 order-retry-vt-0, 1, 2...
        return Executors.newThreadPerTaskExecutor(factory);
    }
}
