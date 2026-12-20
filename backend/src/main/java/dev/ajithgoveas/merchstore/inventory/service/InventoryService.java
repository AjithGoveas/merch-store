package dev.ajithgoveas.merchstore.inventory.service;

import dev.ajithgoveas.merchstore.inventory.api.StockMovementRequest;
import dev.ajithgoveas.merchstore.inventory.api.InventoryItemResponse;
import dev.ajithgoveas.merchstore.inventory.api.StockMovementResponse;
import dev.ajithgoveas.merchstore.inventory.domain.InventoryItem;
import dev.ajithgoveas.merchstore.product.domain.Product;
import dev.ajithgoveas.merchstore.inventory.domain.StockMovement;
import dev.ajithgoveas.merchstore.warehouse.domain.Warehouse;
import dev.ajithgoveas.merchstore.shared.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.shared.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.inventory.domain.InventoryItemRepository;
import dev.ajithgoveas.merchstore.product.domain.ProductRepository;
import dev.ajithgoveas.merchstore.inventory.domain.StockMovementRepository;
import dev.ajithgoveas.merchstore.warehouse.domain.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryService {
    private final InventoryItemRepository inventoryItemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;

    @Transactional
    public StockMovementResponse recordMovement(StockMovementRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product with ID '" + request.productId() + "' not found"));
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse with ID '" + request.warehouseId() + "' not found"));

        if(!warehouse.isActive()) {
            throw new BusinessRuleException("Cannot record stock movement for inactive warehouse '" + warehouse.getCode() + "'");
        }

        InventoryItem inventoryItem = inventoryItemRepository
                .findByProductIdAndWarehouseIdForUpdate(product.getId(), warehouse.getId())
                .orElseGet(() -> InventoryItem.builder()
                        .product(product)
                        .warehouse(warehouse)
                        .availableQuantity(0)
                        .build());
        if (request.reorderThreshold() != null) {
            inventoryItem.setReorderThreshold(request.reorderThreshold());
        }

        int quantityDelta = switch (request.movementType()) {
            case INBOUND, ADJUSTMENT -> request.quantity();
            case OUTBOUND -> -request.quantity();
        };

        int newBalance = inventoryItem.getAvailableQuantity() + quantityDelta;
        if (newBalance < 0) {
            throw new BusinessRuleException(String.format(
                    "Insufficient stock for SKU '%s' in warehouse '%s'. Available: %d, Requested delta: %d",
                    product.getSku(), warehouse.getCode(), inventoryItem.getAvailableQuantity(), quantityDelta
            ));
        }

        inventoryItem.setAvailableQuantity(newBalance);
        InventoryItem savedItem = inventoryItemRepository.save(inventoryItem);

        StockMovement stockMovement = StockMovement.builder()
                .inventoryItem(savedItem)
                .movementType(request.movementType())
                .quantityDelta(quantityDelta)
                .balanceAfter(newBalance)
                .referenceId(request.referenceId())
                .reason(request.reason())
                .build();

        return StockMovementResponse.from(stockMovementRepository.save(stockMovement));
    }

    public List<InventoryItemResponse> getInventoryByProduct(Long productId) {
        if(!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product with ID '" + productId + "' not found");
        }

        return inventoryItemRepository.findByProductId(productId).stream()
                .map(InventoryItemResponse::from)
                .toList();
    }

    public List<InventoryItemResponse> getInventoryByWarehouse(Long warehouseId) {
        if(!warehouseRepository.existsById(warehouseId)) {
            throw new ResourceNotFoundException("Warehouse with ID '" + warehouseId + "' not found");
        }

        return inventoryItemRepository.findByWarehouseId(warehouseId).stream()
                .map(InventoryItemResponse::from)
                .toList();
    }

    public Page<StockMovementResponse> getMovementHistory(Long inventoryItemId, Pageable pageable) {
        if(!inventoryItemRepository.existsById(inventoryItemId)) {
            throw new ResourceNotFoundException("Inventory item with ID '" + inventoryItemId + "' not found");
        }

        return stockMovementRepository.findByInventoryItemId(inventoryItemId, pageable)
                .map(StockMovementResponse::from);
    }

    public Page<InventoryItemResponse> getLowStockItems(Long warehouseId, Pageable pageable) {
        return inventoryItemRepository.findLowStock(warehouseId, pageable)
                .map(InventoryItemResponse::from);
    }
}
