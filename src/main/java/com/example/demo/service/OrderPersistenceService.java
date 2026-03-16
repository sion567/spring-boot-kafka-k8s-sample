package com.example.demo.service;

import com.example.demo.entity.OrderEntity;
import com.example.demo.entity.OrderItemEntity;
import com.example.demo.mapper.OrderMapper;
import com.example.demo.repository.OrderRepository;
import com.example.order.generated.Order;
import com.example.order.generated.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderPersistenceService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;

    @Transactional
    public void saveOrder(Order proto) {
        OrderEntity entity = new OrderEntity();

        // 1. 基础字段映射
        entity.setId(proto.getOrderId());
        entity.setUserId(proto.getUserId());
        entity.setTotalAmount(proto.getTotalAmount());

        // 2. 枚举映射 (Proto Enum 0-based int -> JPA String)
        entity.setStatus(OrderStatus.valueOf(proto.getStatus().name()));

        // 3. 时间戳转换 (Google Timestamp -> Java Instant)
        entity.setCreatedAt(Instant.ofEpochSecond(proto.getCreatedAt().getSeconds()));

        // 4. 集合转换
        List<OrderItemEntity> itemEntities = proto.getItemsList().stream()
                .map(item -> {
                    OrderItemEntity ie = new OrderItemEntity();
                    ie.setProductId(item.getProductId());
                    ie.setQuantity(item.getQuantity());
                    ie.setUnitPrice(item.getUnitPrice());
                    return ie;
                }).collect(Collectors.toList());

        entity.setItems(itemEntities);

        // 5. 执行保存 (在虚拟线程中，此处的阻塞保存非常廉价)
        orderRepository.save(entity);
    }

    @Transactional
    public void handleOrder(Order protoOrder) {
        // MapStruct 生成的代碼本質是原生的 get/set，性能極高
        OrderEntity entity = orderMapper.protoToEntity(protoOrder);

        // 保存到數據庫
        orderRepository.save(entity);
    }
}
