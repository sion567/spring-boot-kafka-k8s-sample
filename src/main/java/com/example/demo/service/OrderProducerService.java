package com.example.demo.service;

import com.example.demo.dto.OrderRequest;
import com.example.demo.mapper.OrderMapper;
import com.example.order.generated.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderProducerService {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final Executor virtualTaskExecutor;
    private final OrderMapper orderMapper;
    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_BACKOFF = 1000; // 初始退避 1秒


    public void sendOrder(Order proto) throws ExecutionException, InterruptedException, TimeoutException {
//        kafkaTemplate.send("orders", proto.toByteArray()).get(5, TimeUnit.SECONDS);
        sendMessageWithRetry("orders", proto.toByteArray());
    }

    public void sendMessageWithRetry(String topic, byte[] data) {
        CompletableFuture.runAsync(() -> {
            int attempt = 0;
            long backoff = INITIAL_BACKOFF;

            Exception lastException = null;

            while (attempt <= MAX_RETRIES) {
                try {
                    // 执行发送
                    kafkaTemplate.send(topic, data).get(); // 注意：这里用了 get() 来捕获异常
                    System.out.println("消息发送成功: " + data);
                    return; // 发送成功，直接退出
                } catch (Exception e) {
                    lastException = e;
                    attempt++;

                    if (attempt > MAX_RETRIES) {
                        break; // 跳出循环，准备抛出异常
                    }
                    System.out.println("发送失败，第 " + attempt + " 次重试，原因: " + e.getMessage());
                    try {
                        // 在虚拟线程中，sleep 不会阻塞操作系统线程
                        // 它只是把虚拟线程挂起，CPU 会去处理其他任务
                        Thread.sleep(backoff);
                        backoff *= 2; // 指数退避 (1s, 2s, 4s...)
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("重试被中断", ie);
                    }
                }
            }

            // 1. 记录日志
            log.error("消息发送彻底失败，进入死信队列: {}", data);
            // 这里可以写入数据库、本地文件或死信 Topic，稍后人工处理
            handleFailureMessage(topic, data, lastException);
        }, virtualTaskExecutor); // 使用虚拟线程执行器
    }

    // 处理彻底失败的消息
    private void handleFailureMessage(String topic, byte[] data, Exception e) {
        // 例如：写入 MongoDB 的 failed_messages 集合，或者发邮件告警
        // 发送到 Kafka 的 DLQ Topic
        kafkaTemplate.send("my-app-dlq", data);
        // 或者落地到本地文件/数据库（更保险）
        // fileDlqStore.save(data);
    }
}


// resilience4j
/*
<dependency>
  <groupId>io.github.resilience4j</groupId>
  <artifactId>resilience4j-retry</artifactId>
  <version>2.1.0</version>
</dependency>


// 配置重试规则 (可以在配置类中定义)
RetryConfig retryConfig = RetryConfig.custom()
  .maxAttempts(3)
  .waitDuration(Duration.ofMillis(1000))
  .intervalFunction(IntervalFunction.ofExponentialBackoff(2.0)) // 指数退避
  .retryExceptions(KafkaException.class) // 指定哪些异常重试
  .build();

Retry retry = Retry.of("kafkaRetry", retryConfig);

// 在发送方法中使用
CompletableFuture.runAsync(() -> {
  // 使用装饰器模式包装发送逻辑
  Supplier<String> supplier = Retry.decorateSupplier(retry, () -> {
    try {
      // send 返回的是 Future，我们需要阻塞等待结果来触发重试
      kafkaTemplate.send("topic", "data").get();
      return "success";
    } catch (Exception e) {
      // 将检查异常包装成运行时异常，让 Resilience4j 捕获
      throw new RuntimeException(e);
    }
  });

  Try.ofSupplier(supplier)
    .onFailure(throwable -> {
      // 所有重试都失败了
      System.err.println("彻底失败: " + throwable.getMessage());
    });
}, virtualTaskExecutor());

// 使用另一个线程池（比如固定线程池）异步写入数据库或本地文件
@Autowired
@Qualifier("fixedThreadPool") // 一个普通的平台线程池
private Executor fixedPool;

private void handleFailureMessage(String topic, String data, Exception e) {
  CompletableFuture.runAsync(() -> {
    // 1. 写入 MySQL 的 failed_kafka_message 表，状态为 "PENDING"
    // 2. 或者写入本地磁盘文件 (Append)
    // 3. 启动一个定时任务 (ScheduledExecutorService)，每隔 5 分钟扫描数据库里状态为 PENDING 的消息，尝试重新发送
  }, fixedPool);
}
 */