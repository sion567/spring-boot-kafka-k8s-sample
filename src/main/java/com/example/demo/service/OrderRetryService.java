package com.example.demo.service;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderRetryService {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final Executor virtualThreadExecutor;

    // 使用虚拟线程执行重试逻辑，不占用系统资源
    public void retrySend(String orderId, byte[] payload) {
        CompletableFuture.runAsync(() -> {
            int attempts = 0;
            boolean success = false;
            while (attempts < 3 && !success) {
                try {
                    attempts++;
                    kafkaTemplate.send("orders-topic", orderId, payload).get(5, TimeUnit.SECONDS);
                    success = true;
                    log.info("訂單 {} 補償發送成功", orderId);
                } catch (Exception e) {
                    log.warn("第 {} 次补偿发送失败: {}", attempts, e.getMessage());
                    LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(2)); // 简单退避
                }
            }
            if (!success) {
                // 彻底失败：写入数据库错误表，等待人工介入
                saveToErrorTable(orderId, payload);
            }
        }, virtualThreadExecutor); // 指定使用 Java 21 虚拟线程
    }

    private void saveToErrorTable(String orderId, byte[] payload) {
        //TODO
    }
}
