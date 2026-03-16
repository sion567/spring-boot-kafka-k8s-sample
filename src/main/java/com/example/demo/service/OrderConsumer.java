package com.example.demo.service;

import com.example.demo.repository.OrderRepository;
import com.example.order.generated.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.DltStrategy;
import org.springframework.kafka.retrytopic.SameIntervalTopicReuseStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderConsumer {

    private final OrderPersistenceService persistenceService;
    private final OrderRepository orderRepository;

    @RetryableTopic(
            attempts = "3",
            backOff = @BackOff(delay = 2000, multiplier = 2.0),
            sameIntervalTopicReuseStrategy = SameIntervalTopicReuseStrategy.SINGLE_TOPIC,
            dltStrategy = DltStrategy.FAIL_ON_ERROR
    )
    @KafkaListener(topics = "orders-topic", groupId = "order-group")
    public void onMessage(Order protoOrder, @Header(KafkaHeaders.RECEIVED_KEY) String orderId) {
        log.info("虚拟线程 [{}] 处理订单: {}", Thread.currentThread().getName(), orderId);

        // 1. 幂等性校验
        if (orderRepository.existsById(orderId)) {
            log.warn("订单 {} 已存在，跳过处理", orderId);
            return;
        }

        // 2. 保存数据
        persistenceService.saveOrder(protoOrder);
    }

    @DltHandler
    public void handleDlt(Order protoOrder, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        log.error("订单 {} 彻底失败，已进入死信队列. 来源 Topic: {}",
                protoOrder.getOrderId(), topic);
        // 其他操作
    }
}
