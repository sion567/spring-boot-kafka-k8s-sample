package com.example.demo.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.util.Map;

@Configuration
public class KafkaTopicConfig {
    @Bean
    public NewTopic orderTopic() {
        // 如果 Topic 不存在，啟動時自動創建 16 個分區
        // 如果已存在，它不會報錯
        return TopicBuilder.name("orders-topic")
                .partitions(16)
                .replicas(1)
                .configs(Map.of("retention.ms", "604800000")) // 線上配置保存 7 天
                .build();
    }
}
