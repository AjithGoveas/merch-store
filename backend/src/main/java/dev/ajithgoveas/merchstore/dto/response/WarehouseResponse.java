package dev.ajithgoveas.merchstore.dto.response;

import dev.ajithgoveas.merchstore.entities.Warehouse;

import java.time.Instant;

public record WarehouseResponse(
        Long id,
        String code,
        String name,
        String location,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static WarehouseResponse from(Warehouse warehouse) {
        return new WarehouseResponse(
                warehouse.getId(),
                warehouse.getCode(),
                warehouse.getName(),
                warehouse.getLocation(),
                warehouse.isActive(),
                warehouse.getCreatedAt(),
                warehouse.getUpdatedAt()
        );
    }
}
