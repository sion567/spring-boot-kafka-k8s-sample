package com.example.demo.controller;

import com.example.order.generated.Order;
import com.example.order.generated.OrderItem;
import com.example.order.generated.OrderStatus;
import com.example.demo.dto.OrderRequest;
import com.google.protobuf.Timestamp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED) // 返回 202 狀態碼，表示請求已受理
    public void createOrder(@RequestBody OrderRequest request) {
        // 1. 生成唯一的ID (Key)
        String orderId = UUID.randomUUID().toString();

        // 2. 将 DTO 转换为 Protobuf 对象
        Order order = Order.newBuilder()
                .setOrderId(orderId)
                .setUserId(request.getUserId())
                .setStatus(OrderStatus.PENDING)
                .setTotalAmount(request.getTotalAmount())
                .setCreatedAt(Timestamp.newBuilder()
                        .setSeconds(Instant.now().getEpochSecond())
                        .build())
                .addAllItems(request.getItems().stream()
                        .map(item -> OrderItem.newBuilder()
                                .setProductId(item.getProductId())
                                .setProductName(item.getProductName())
                                .setUnitPrice(item.getUnitPrice())
                                .setQuantity(item.getQuantity())
                                .build())
                        .collect(Collectors.toList()))
                .build();

        // 3. 发送到 Kafka (在 Java 21 虚拟线程下，这里的异步回调非常轻量)
        kafkaTemplate.send("orders-topic", orderId, order.toByteArray())
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("订单已发送成功至 Kafka: ID={}, 分区={}",
                                orderId, result.getRecordMetadata().partition());
                    } else {
                        log.error("订单发送失败: ID={}, 错误={}", orderId, ex.getMessage());
                        // 這裏可以考慮記錄到本地日誌或進行補償處理
                    }
                });

        log.debug("订单 {} 已提交至发送队列", orderId);
    }
}
