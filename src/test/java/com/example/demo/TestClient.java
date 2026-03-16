package com.example.demo;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public class TestClient {

    private static void test1() {
        {
            String jsonBody = """
            {
                "userId": 999,
                "totalAmount": 299.5,
                "items": [
                    {
                        "productId": "PROD-100",
                        "productName": "Java 21 實戰",
                        "unitPrice": 299.5,
                        "quantity": 1
                    }
                ]
            }
            """;

            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                HttpClient client = HttpClient.newBuilder()
                        .executor(executor)
                        .build();

                IntStream.range(0, 100).forEach(i -> executor.submit(() -> {
                    try {
                        HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create("http://localhost:8080/api/v1/orders"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                                .build();

                        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                        System.out.println("請求 [" + i + "] 狀態碼: " + response.statusCode());
                    } catch (Exception e) {
                        System.err.println("請求失敗: " + e.getMessage());
                    }
                }));
            } // executor.close() 會自動等待所有虛擬線程任務完成

            System.out.println("所有測試請求已發送完成！");
        }
    }
    private static void test2() {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {

            HttpClient

                    client = HttpClient.newBuilder()
                    .executor(executor)
                    .build();

            String jsonBody = """
                {
                    "userId": 999,
                    "totalAmount": 299.5,
                    "items": [
                        { "productId": "PROD-100", "productName": "Java 21 實戰", "unitPrice": 299.5, "quantity": 1 }
                    ]
                }
                """;

            System.out.println("🚀 正在發送 1000 個併發請求...");

            // 2. 提交任務
            IntStream.range(0, 1000).forEach(i -> executor.submit(() -> {
                try {
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create("http://localhost:8080/api/v1/orders"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                            .build();

                    // 使用同步 send，因為在虛擬線程內阻塞是廉價的，且更易控
                    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                    if (i % 100 == 0) {
                        System.out.println("已完成 " + i + " 請求，狀態碼: " + response.statusCode());
                    }
                } catch (Exception e) {
                    System.err.println("請求 [" + i + "] 失敗: " + e.getMessage());
                }
            }));

            // 3. Executor 在 try 塊結束時會調用 close()，它會等待所有虛擬線程執行完畢
            System.out.println("⌛ 等待任務全部結束...");
        }

        System.out.println("✅ 所有測試請求已處理完成！");
    }


    // 1. 定義全局單例 HttpClient，避免頻繁創建/關閉 Selector
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            // 這裡不顯式指定 executor，讓它使用默認池，或者手動指定一個不被隨意關閉的池
            .build();
    private static void test3() throws InterruptedException {
        int totalRequests = 1000;
        var latch = new CountDownLatch(totalRequests);
        var successCount = new AtomicInteger(0);
        var failCount = new AtomicInteger(0);

        String jsonBody = """
                {
                    "userId": 999,
                    "totalAmount": 299.5,
                    "items": [
                        { "productId": "PROD-100", "productName": "Java 21 實戰", "unitPrice": 299.5, "quantity": 1 }
                    ]
                }
                """;

        System.out.println("🚀 啟動虛擬線程壓測，目標請求數: " + totalRequests);
        long startTime = System.currentTimeMillis();

        // 2. 使用虛擬線程執行器提交任務
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < totalRequests; i++) {
                final int index = i;
                executor.submit(() -> {
                    try {
                        HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create("http://localhost:8080/api/v1/orders"))
                                .header("Content-Type", "application/json")
                                .timeout(Duration.ofSeconds(5))
                                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                                .build();

                        // 3. 在虛擬線程中使用同步發送，邏輯最穩
                        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

                        if (response.statusCode() >= 200 && response.statusCode() < 300) {
                            successCount.incrementAndGet();
                        } else {
                            failCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        failCount.incrementAndGet();
                        // 這裡不會再報 selector manager closed，因為 CLIENT 是全局的
                        System.err.println("請求 [" + index + "] 異常: " + e.getMessage());
                    } finally {
                        latch.countDown();
                    }
                });
            }
            // 4. 等待所有請求發送完畢
            latch.await();
        }

        long duration = System.currentTimeMillis() - startTime;
        System.out.println("\n--- 壓測結果 ---");
        System.out.println("✅ 成功數: " + successCount.get());
        System.out.println("❌ 失敗數: " + failCount.get());
        System.out.println("⏱️ 總耗時: " + duration + " ms");
        System.out.println("📊 平均吞吐量 (TPS): " + (successCount.get() * 1000.0 / duration));
    }

    public static void main(String[] args) {
        try {
            test3();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
