package com.dishy.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartDto {

    private Long id;
    private Long userId;
    private Long restaurantId;
    private String restaurantName;

    @Builder.Default
    private List<CartItemDto> items = new ArrayList<>();

    private BigDecimal total;
}
