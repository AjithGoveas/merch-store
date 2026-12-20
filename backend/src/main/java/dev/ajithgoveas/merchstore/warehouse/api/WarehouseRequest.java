package dev.ajithgoveas.merchstore.warehouse.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WarehouseRequest(
        @NotBlank(message = "Warehouse code is required")
        @Size(max = 32, message = "Warehouse code must not exceed 32 characters")
        String code,

        @NotBlank(message = "Warehouse name is required")
        String name,

        @NotBlank(message = "Warehouse location is required")
        String location,

        Boolean active // Nullable on create (defaults to true in service/entity); used on update
) {}
