package com.example.demo;

import com.example.demo.dto.OrderRequest;
import com.example.demo.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EmbeddedKafka(partitions = 1, topics = {"orders-topic"})
public class OrderFullChainTest {

//    @Autowired
//    private TestRestTemplate restTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    public void testFullOrderFlow() {
        // 1. 構造前端 JSON 請求對象 (DTO)
        OrderRequest request = new OrderRequest();
        request.setUserId(888L);
        request.setTotalAmount(199.0);
//        request.setItems(List.of(
//                new OrderRequest.ItemDTO("P01", "測試商品", 199.0, 1)
//        ));

        // 2. 模擬 Controller 調用 (HTTP POST)
//        ResponseEntity<Void> response = restTemplate.postForEntity("/api/v1/orders", request, Void.class);

        // 3. 斷言 Controller 返回 202 Accepted
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        // 4. 異步等待消息流轉 (Kafka -> Consumer -> H2)
        // 因為是虛擬線程異步處理，需要等待幾秒
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            var orders = orderRepository.findAll();
            assertThat(orders).isNotEmpty();
            assertThat(orders.get(0).getUserId()).isEqualTo(888L);
            assertThat(orders.get(0).getItems()).hasSize(1);
            System.out.println("全鏈路測試通過！H2 數據庫已確認記錄。");
        });
    }
}