package dev.ajithgoveas.merchstore.inventory.api;

import dev.ajithgoveas.merchstore.inventory.domain.MovementType;
import dev.ajithgoveas.merchstore.inventory.domain.StockMovement;

import java.time.Instant;

public record StockMovementResponse(
        Long id,
        Long inventoryItemId,
        MovementType movementType,
        Integer quantityDelta,
        Integer balanceAfter,
        String referenceId,
        String reason,
        Instant createdAt
) {
    public static StockMovementResponse from(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getInventoryItem().getId(),
                movement.getMovementType(),
                movement.getQuantityDelta(),
                movement.getBalanceAfter(),
                movement.getReferenceId(),
                movement.getReason(),
                movement.getCreatedAt()
        );
    }
}
