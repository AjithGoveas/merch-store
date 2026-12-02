package dev.ajithgoveas.merchstore.controllers;

import dev.ajithgoveas.merchstore.dto.request.StockMovementRequest;
import dev.ajithgoveas.merchstore.dto.response.InventoryItemResponse;
import dev.ajithgoveas.merchstore.dto.response.StockMovementResponse;
import dev.ajithgoveas.merchstore.services.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
    public ResponseEntity<List<StockMovementResponse>> getMovementHistory(@PathVariable Long inventoryItemId) {
        List<StockMovementResponse> movements = inventoryService.getMovementHistory(inventoryItemId);
        return ResponseEntity.status(HttpStatus.OK).body(movements);
    }
}
