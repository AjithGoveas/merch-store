package dev.ajithgoveas.merchstore.controllers;

import dev.ajithgoveas.merchstore.dto.request.StockMovementRequest;
import dev.ajithgoveas.merchstore.dto.response.InventoryItemResponse;
import dev.ajithgoveas.merchstore.dto.response.StockMovementResponse;
import dev.ajithgoveas.merchstore.services.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService inventoryService;

    @PostMapping("/movements")
    public ResponseEntity<StockMovementResponse> recordStockMovement(@Valid @RequestBody StockMovementRequest stockMovementRequest) {
        StockMovementResponse response = inventoryService.recordMovement(stockMovementRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<InventoryItemResponse>> getInventoryByProduct(@PathVariable Long productId) {
        List<InventoryItemResponse> inventoryItems = inventoryService.getInventoryByProduct(productId);
        return ResponseEntity.status(HttpStatus.OK).body(inventoryItems);
    }

    @GetMapping("/warehouse/{warehouseId}")
    public ResponseEntity<List<InventoryItemResponse>> getInventoryByWarehouse(@PathVariable Long warehouseId) {
        List<InventoryItemResponse> inventoryItems = inventoryService.getInventoryByWarehouse(warehouseId);
        return ResponseEntity.status(HttpStatus.OK).body(inventoryItems);
    }

    @GetMapping("/{inventoryItemId}/movements")
    public ResponseEntity<Page<StockMovementResponse>> getMovementHistory(
            @PathVariable Long inventoryItemId,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<StockMovementResponse> movements = inventoryService.getMovementHistory(inventoryItemId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(movements);
    }

    @GetMapping("/low-stock")
    public ResponseEntity<Page<InventoryItemResponse>> getLowStockItems(
            @RequestParam(required = false) Long warehouseId,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        Page<InventoryItemResponse> items = inventoryService.getLowStockItems(warehouseId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(items);
    }
}
