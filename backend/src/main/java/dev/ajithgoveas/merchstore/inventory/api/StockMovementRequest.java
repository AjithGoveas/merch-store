package dev.ajithgoveas.merchstore.inventory.api;

import dev.ajithgoveas.merchstore.inventory.domain.MovementType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockMovementRequest(
        @NotNull(message = "Product ID is required")
        Long productId,

        @NotNull(message = "Warehouse ID is required")
        Long warehouseId,

        @NotNull(message = "Movement type is required")
        MovementType movementType,

        @NotNull(message = "Quantity is required")
        Integer quantity,

        @Min(value = 0, message = "Reorder threshold must be greater than or equal to 0")
        Integer reorderThreshold, // Optional: initializes/updates threshold if provided

        @Size(max = 100, message = "Reference ID must not exceed 100 characters")
        String referenceId,

        @Size(max = 255, message = "Reason must not exceed 255 characters")
        String reason
) {
    @AssertTrue(message = "Quantity must be positive for INBOUND/OUTBOUND and non-zero for ADJUSTMENT")
    public boolean isQuantityValidForMovementType() {
        if (movementType == null || quantity == null) {
            return true; // Let @NotNull handle null fields
        }
        return switch (movementType) {
            case INBOUND, OUTBOUND -> quantity > 0;
            case ADJUSTMENT -> quantity != 0;
        };
    }
}
