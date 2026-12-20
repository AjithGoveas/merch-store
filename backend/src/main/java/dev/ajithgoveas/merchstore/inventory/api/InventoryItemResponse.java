package dev.ajithgoveas.merchstore.inventory.api;

import dev.ajithgoveas.merchstore.inventory.domain.InventoryItem;

import java.time.Instant;

public record InventoryItemResponse(
        Long id,
        Long productId,
        String productSku,
        String productName,
        Long warehouseId,
        String warehouseCode,
        String warehouseName,
        Integer availableQuantity,
        Integer reorderThreshold,
        boolean lowStock,
        Instant createdAt,
        Instant updatedAt
) {
    public static InventoryItemResponse from(InventoryItem item) {
        return new InventoryItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getWarehouse().getId(),
                item.getWarehouse().getCode(),
                item.getWarehouse().getName(),
                item.getAvailableQuantity(),
                item.getReorderThreshold(),
                item.getAvailableQuantity() <= item.getReorderThreshold(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
