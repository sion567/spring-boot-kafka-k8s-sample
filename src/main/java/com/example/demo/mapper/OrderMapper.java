package com.example.demo.mapper;

import com.example.demo.dto.OrderRequest;
import com.example.order.generated.Order;
import com.example.order.generated.OrderItem;
import com.example.demo.entity.OrderEntity;
import com.example.demo.entity.OrderItemEntity;
import org.mapstruct.*;
import java.time.Instant;

@Mapper(
        componentModel = "spring", // 讓 Spring 自動注入此 Mapper
        collectionMappingStrategy = CollectionMappingStrategy.ADDER_PREFERRED,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface OrderMapper {

    // 1. 主對象映射
    @Mapping(target = "id", source = "orderId")
    @Mapping(target = "createdAt", source = "createdAt", qualifiedByName = "timestampToInstant")
    @Mapping(target = "items", source = "itemsList") // Protobuf 的列表 getter 默認帶 List 後綴
    OrderEntity protoToEntity(Order proto);

    // 2. 子對象映射 (OrderItem -> OrderItemEntity)
    @Mapping(target = "id", ignore = true) // 數據庫自增 ID 通常忽略
    @Mapping(target = "order", ignore = true)
    OrderItemEntity itemProtoToEntity(OrderItem proto);

    // 3. 自定義轉換：Google Timestamp -> Java Instant
    @Named("timestampToInstant")
    default Instant mapTimestamp(com.google.protobuf.Timestamp timestamp) {
        if (timestamp == null) return null;
        return Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
    }

//    @Mapping(target = "orderId", source = "id") // 如果字段名不同，用這個對齊
//    Order toProto(OrderRequest request);
//
//    // 如果有嵌套對象，MapStruct 也會自動處理
//    OrderItem toProtoItem(OrderRequest.ItemDTO item);
//    // 4. 枚举映射：MapStruct 會自動根據名字匹配 OrderStatus
}
