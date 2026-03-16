package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.retrytopic.RetryTopicConfiguration;
import org.springframework.kafka.retrytopic.RetryTopicConfigurationBuilder;
import org.springframework.kafka.retrytopic.SameIntervalTopicReuseStrategy;

@Configuration
@EnableKafka
public class KafkaRetryConfig {

    @Bean
    public RetryTopicConfiguration orderRetryConfig(KafkaTemplate<String, byte[]> template) {
        return RetryTopicConfigurationBuilder
                .newInstance()
                .fixedBackOff(2000) // 重試間隔 2 秒
                .maxAttempts(3)     // 總共嘗試 3 次（1次原始 + 2次重試）
                // 策略：所有重試指向同一個 Topic，減少 Strimzi 的分區壓力
                .sameIntervalTopicReuseStrategy(SameIntervalTopicReuseStrategy.SINGLE_TOPIC)
                // 設置 DLT 策略：失敗後發送到 .DLT 後綴的 Topic
                .dltHandlerMethod("orderConsumer", "handleDlt")
                .create(template);
    }
}
