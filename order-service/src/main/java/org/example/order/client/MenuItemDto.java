package org.example.order.client;

import java.math.BigDecimal;

/**
 * Copie locale du contrat renvoye par menu-service (GET /api/v1/menu-items/{id}).
 */
public record MenuItemDto(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String category,
        boolean available
) {
}
