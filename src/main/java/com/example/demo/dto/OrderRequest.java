package com.example.demo.dto;

import lombok.Data;

import java.util.List;

@Data
public class OrderRequest {
    private Long userId;
    private Double totalAmount;
    private List<ItemDTO> items;

    @Data
    public static class ItemDTO {
        private String productId;
        private String productName;
        private Double unitPrice;
        private Integer quantity;
    }
}