package com.example.demo.repository;

import com.example.demo.entity.OrderEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<OrderEntity, String> {

    // 使用 EntityGraph 在查詢 Order 時一次性抓取 OrderItems (解決 N+1 問題)
    // 這對於關閉 OSIV 後在 Service 層處理數據至關重要
    @EntityGraph(attributePaths = {"items"})
    Optional<OrderEntity> findWithItemsById(String id);

    // 檢查訂單是否存在（用於冪等性校驗，性能比 findById 更高）
    boolean existsById(String id);
}
