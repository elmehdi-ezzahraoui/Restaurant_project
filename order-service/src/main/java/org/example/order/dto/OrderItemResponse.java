package org.example.order.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long menuItemId,
        String menuItemName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal
) {
}
