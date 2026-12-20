package dev.ajithgoveas.merchstore.inventory.service;

import dev.ajithgoveas.merchstore.inventory.api.StockMovementRequest;
import dev.ajithgoveas.merchstore.inventory.api.InventoryItemResponse;
import dev.ajithgoveas.merchstore.inventory.api.StockMovementResponse;
import dev.ajithgoveas.merchstore.inventory.domain.InventoryItem;
import dev.ajithgoveas.merchstore.inventory.domain.MovementType;
import dev.ajithgoveas.merchstore.product.domain.Product;
import dev.ajithgoveas.merchstore.inventory.domain.StockMovement;
import dev.ajithgoveas.merchstore.warehouse.domain.Warehouse;
import dev.ajithgoveas.merchstore.shared.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.shared.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.inventory.domain.InventoryItemRepository;
import dev.ajithgoveas.merchstore.product.domain.ProductRepository;
import dev.ajithgoveas.merchstore.inventory.domain.StockMovementRepository;
import dev.ajithgoveas.merchstore.warehouse.domain.WarehouseRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryService unit tests")
class InventoryServiceTest {

    private static final Long PRODUCT_ID = 1L;
    private static final Long WAREHOUSE_ID = 2L;
    private static final Long INVENTORY_ITEM_ID = 10L;

    @Mock
    private InventoryItemRepository inventoryItemRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private WarehouseRepository warehouseRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private final Product product = Product.builder()
            .id(PRODUCT_ID)
            .sku("SKU-1")
            .name("Classic Tee")
            .unitPrice(new BigDecimal("19.99"))
            .build();

    private final Warehouse activeWarehouse = Warehouse.builder()
            .id(WAREHOUSE_ID)
            .code("WH-1")
            .name("Main Warehouse")
            .location("New York")
            .active(true)
            .build();

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Warehouse warehouse(boolean active) {
        return Warehouse.builder()
                .id(WAREHOUSE_ID)
                .code("WH-1")
                .name("Main Warehouse")
                .location("New York")
                .active(active)
                .build();
    }

    private InventoryItem inventoryItem(int availableQuantity, int reorderThreshold) {
        return InventoryItem.builder()
                .id(INVENTORY_ITEM_ID)
                .product(product)
                .warehouse(activeWarehouse)
                .availableQuantity(availableQuantity)
                .reorderThreshold(reorderThreshold)
                .build();
    }

    private static StockMovementRequest movement(MovementType type, int quantity, Integer reorderThreshold) {
        return new StockMovementRequest(
                PRODUCT_ID,
                WAREHOUSE_ID,
                type,
                quantity,
                reorderThreshold,
                "REF-001",
                "stock operation"
        );
    }

    private void stubProductAndWarehouse(Warehouse warehouse) {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(WAREHOUSE_ID)).thenReturn(Optional.of(warehouse));
    }

    private void stubExistingInventory(InventoryItem item) {
        when(inventoryItemRepository.findByProductIdAndWarehouseIdForUpdate(PRODUCT_ID, WAREHOUSE_ID))
                .thenReturn(Optional.of(item));
    }

    private void stubSaves() {
        when(inventoryItemRepository.save(any(InventoryItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(stockMovementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private StockMovementResponse assertRecordedMovement(InventoryItem item,
                                                         StockMovementRequest request,
                                                         int expectedDelta,
                                                         int expectedBalance) {
        stubProductAndWarehouse(activeWarehouse);
        stubExistingInventory(item);
        stubSaves();

        StockMovementResponse response = inventoryService.recordMovement(request);

        assertThat(response.movementType()).isEqualTo(request.movementType());
        assertThat(response.quantityDelta()).isEqualTo(expectedDelta);
        assertThat(response.balanceAfter()).isEqualTo(expectedBalance);
        assertThat(response.referenceId()).isEqualTo(request.referenceId());
        assertThat(response.reason()).isEqualTo(request.reason());
        assertThat(item.getAvailableQuantity()).isEqualTo(expectedBalance);

        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(captor.capture());
        StockMovement savedMovement = captor.getValue();
        assertThat(savedMovement.getInventoryItem()).isSameAs(item);
        assertThat(savedMovement.getMovementType()).isEqualTo(request.movementType());
        assertThat(savedMovement.getQuantityDelta()).isEqualTo(expectedDelta);
        assertThat(savedMovement.getBalanceAfter()).isEqualTo(expectedBalance);
        assertThat(savedMovement.getReferenceId()).isEqualTo(request.referenceId());
        assertThat(savedMovement.getReason()).isEqualTo(request.reason());

        return response;
    }

    // ------------------------------------------------------------------
    // recordMovement - missing parents
    // ------------------------------------------------------------------

    @Test
    @DisplayName("recordMovement throws ResourceNotFoundException when the product does not exist")
    void recordMovement_throwsWhenProductMissing() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.recordMovement(movement(MovementType.INBOUND, 5, null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(String.valueOf(PRODUCT_ID));

        verify(warehouseRepository, never()).findById(any());
        verifyNoInteractions(inventoryItemRepository, stockMovementRepository);
    }

    @Test
    @DisplayName("recordMovement throws ResourceNotFoundException when the warehouse does not exist")
    void recordMovement_throwsWhenWarehouseMissing() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(WAREHOUSE_ID)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.recordMovement(movement(MovementType.INBOUND, 5, null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(String.valueOf(WAREHOUSE_ID));

        verifyNoInteractions(inventoryItemRepository, stockMovementRepository);
    }

    // ------------------------------------------------------------------
    // recordMovement - inactive warehouse
    // ------------------------------------------------------------------

    @Test
    @DisplayName("recordMovement rejects an inactive warehouse without any stock or ledger writes")
    void recordMovement_rejectsInactiveWarehouseWithoutWrites() {
        // Arrange
        stubProductAndWarehouse(warehouse(false));

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.recordMovement(movement(MovementType.INBOUND, 5, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("inactive")
                .hasMessageContaining("WH-1");

        verifyNoInteractions(inventoryItemRepository, stockMovementRepository);
    }

    // ------------------------------------------------------------------
    // recordMovement - auto initialization
    // ------------------------------------------------------------------

    @Test
    @DisplayName("recordMovement auto-initializes a missing product/warehouse slot at quantity 0")
    void recordMovement_autoInitializesMissingInventoryItem() {
        // Arrange
        stubProductAndWarehouse(activeWarehouse);
        when(inventoryItemRepository.findByProductIdAndWarehouseIdForUpdate(PRODUCT_ID, WAREHOUSE_ID))
                .thenReturn(Optional.empty());
        stubSaves();

        // Act
        StockMovementResponse response = inventoryService.recordMovement(
                movement(MovementType.INBOUND, 10, null));

        // Assert
        ArgumentCaptor<InventoryItem> captor = ArgumentCaptor.forClass(InventoryItem.class);
        verify(inventoryItemRepository).save(captor.capture());
        InventoryItem savedItem = captor.getValue();
        assertThat(savedItem.getProduct()).isSameAs(product);
        assertThat(savedItem.getWarehouse()).isSameAs(activeWarehouse);
        assertThat(savedItem.getAvailableQuantity()).isEqualTo(10);
        assertThat(response.quantityDelta()).isEqualTo(10);
        assertThat(response.balanceAfter()).isEqualTo(10);
    }

    @Test
    @DisplayName("a newly initialized slot starts at 0, so OUTBOUND is rejected")
    void recordMovement_newSlotStartsAtZero() {
        // Arrange
        stubProductAndWarehouse(activeWarehouse);
        when(inventoryItemRepository.findByProductIdAndWarehouseIdForUpdate(PRODUCT_ID, WAREHOUSE_ID))
                .thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.recordMovement(movement(MovementType.OUTBOUND, 1, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient stock");

        verify(inventoryItemRepository, never()).save(any(InventoryItem.class));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    // ------------------------------------------------------------------
    // recordMovement - reorder threshold handling
    // ------------------------------------------------------------------

    @Test
    @DisplayName("recordMovement applies the supplied reorder threshold")
    void recordMovement_updatesReorderThresholdWhenProvided() {
        // Arrange
        InventoryItem item = inventoryItem(5, 7);
        stubProductAndWarehouse(activeWarehouse);
        stubExistingInventory(item);
        stubSaves();

        // Act
        inventoryService.recordMovement(movement(MovementType.INBOUND, 1, 3));

        // Assert
        ArgumentCaptor<InventoryItem> captor = ArgumentCaptor.forClass(InventoryItem.class);
        verify(inventoryItemRepository).save(captor.capture());
        assertThat(captor.getValue().getReorderThreshold()).isEqualTo(3);
    }

    @Test
    @DisplayName("recordMovement preserves the existing reorder threshold when null is supplied")
    void recordMovement_preservesReorderThresholdWhenNull() {
        // Arrange
        InventoryItem item = inventoryItem(5, 7);
        stubProductAndWarehouse(activeWarehouse);
        stubExistingInventory(item);
        stubSaves();

        // Act
        inventoryService.recordMovement(movement(MovementType.INBOUND, 1, null));

        // Assert
        ArgumentCaptor<InventoryItem> captor = ArgumentCaptor.forClass(InventoryItem.class);
        verify(inventoryItemRepository).save(captor.capture());
        assertThat(captor.getValue().getReorderThreshold()).isEqualTo(7);
    }

    // ------------------------------------------------------------------
    // recordMovement - signed deltas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("INBOUND adds the quantity to the balance")
    void recordMovement_inboundAddsQuantity() {
        assertRecordedMovement(inventoryItem(10, 5), movement(MovementType.INBOUND, 5, null), 5, 15);
    }

    @Test
    @DisplayName("OUTBOUND subtracts the quantity from the balance")
    void recordMovement_outboundSubtractsQuantity() {
        assertRecordedMovement(inventoryItem(10, 5), movement(MovementType.OUTBOUND, 4, null), -4, 6);
    }

    @Test
    @DisplayName("ADJUSTMENT applies a positive quantity as-is")
    void recordMovement_positiveAdjustmentIsAppliedAsIs() {
        assertRecordedMovement(inventoryItem(10, 5), movement(MovementType.ADJUSTMENT, 3, null), 3, 13);
    }

    @Test
    @DisplayName("ADJUSTMENT applies a negative quantity as-is")
    void recordMovement_negativeAdjustmentIsAppliedAsIs() {
        assertRecordedMovement(inventoryItem(10, 5), movement(MovementType.ADJUSTMENT, -4, null), -4, 6);
    }

    // ------------------------------------------------------------------
    // recordMovement - insufficient stock
    // ------------------------------------------------------------------

    @Test
    @DisplayName("recordMovement rejects an OUTBOUND that would make the balance negative")
    void recordMovement_rejectsOutboundBelowZero() {
        // Arrange
        InventoryItem item = inventoryItem(5, 5);
        stubProductAndWarehouse(activeWarehouse);
        stubExistingInventory(item);

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.recordMovement(movement(MovementType.OUTBOUND, 6, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient stock");

        assertThat(item.getAvailableQuantity()).isEqualTo(5);
        verify(inventoryItemRepository, never()).save(any(InventoryItem.class));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    @DisplayName("recordMovement rejects a negative ADJUSTMENT that exceeds current stock")
    void recordMovement_rejectsNegativeAdjustmentBelowZero() {
        // Arrange
        InventoryItem item = inventoryItem(5, 5);
        stubProductAndWarehouse(activeWarehouse);
        stubExistingInventory(item);

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.recordMovement(movement(MovementType.ADJUSTMENT, -6, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient stock");

        assertThat(item.getAvailableQuantity()).isEqualTo(5);
        verify(inventoryItemRepository, never()).save(any(InventoryItem.class));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    // ------------------------------------------------------------------
    // recordMovement - exact-zero boundary
    // ------------------------------------------------------------------

    @Test
    @DisplayName("OUTBOUND may reduce the balance to exactly 0")
    void recordMovement_outboundMayReachExactZero() {
        assertRecordedMovement(inventoryItem(5, 5), movement(MovementType.OUTBOUND, 5, null), -5, 0);
    }

    @Test
    @DisplayName("a negative ADJUSTMENT may reduce the balance to exactly 0")
    void recordMovement_negativeAdjustmentMayReachExactZero() {
        assertRecordedMovement(inventoryItem(5, 5), movement(MovementType.ADJUSTMENT, -5, null), -5, 0);
    }

    // ------------------------------------------------------------------
    // recordMovement - persisted ledger data
    // ------------------------------------------------------------------

    @Test
    @DisplayName("recordMovement saves an updated item and an immutable ledger entry with matching data")
    void recordMovement_savesUpdatedItemAndMatchingLedgerEntry() {
        // Arrange
        InventoryItem item = inventoryItem(10, 5);
        stubProductAndWarehouse(activeWarehouse);
        stubExistingInventory(item);
        stubSaves();
        StockMovementRequest request = new StockMovementRequest(
                PRODUCT_ID, WAREHOUSE_ID, MovementType.INBOUND, 2, 4, "PO-42", "restock");

        // Act
        StockMovementResponse response = inventoryService.recordMovement(request);

        // Assert
        assertThat(response.inventoryItemId()).isEqualTo(INVENTORY_ITEM_ID);
        assertThat(response.referenceId()).isEqualTo("PO-42");
        assertThat(response.reason()).isEqualTo("restock");
        assertThat(item.getAvailableQuantity()).isEqualTo(12);
        assertThat(item.getReorderThreshold()).isEqualTo(4);
    }

    // ------------------------------------------------------------------
    // Queries
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getInventoryByProduct throws ResourceNotFoundException when the product is missing")
    void getInventoryByProduct_throwsWhenProductMissing() {
        // Arrange
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.getInventoryByProduct(PRODUCT_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(String.valueOf(PRODUCT_ID));

        verify(inventoryItemRepository, never()).findByProductId(any());
    }

    @Test
    @DisplayName("getInventoryByProduct maps items and applies the low-stock boundary")
    void getInventoryByProduct_mapsItemsAndLowStockFlag() {
        // Arrange
        InventoryItem atThreshold = inventoryItem(5, 5);
        InventoryItem aboveThreshold = inventoryItem(6, 5);
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(inventoryItemRepository.findByProductId(PRODUCT_ID))
                .thenReturn(List.of(atThreshold, aboveThreshold));

        // Act
        List<InventoryItemResponse> responses = inventoryService.getInventoryByProduct(PRODUCT_ID);

        // Assert
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).productId()).isEqualTo(PRODUCT_ID);
        assertThat(responses.get(0).productSku()).isEqualTo("SKU-1");
        assertThat(responses.get(0).warehouseId()).isEqualTo(WAREHOUSE_ID);
        assertThat(responses.get(0).warehouseCode()).isEqualTo("WH-1");
        assertThat(responses.get(0).lowStock())
                .as("availableQuantity == reorderThreshold must be low stock")
                .isTrue();
        assertThat(responses.get(1).lowStock())
                .as("availableQuantity == reorderThreshold + 1 must not be low stock")
                .isFalse();
    }

    @Test
    @DisplayName("getInventoryByWarehouse throws ResourceNotFoundException when the warehouse is missing")
    void getInventoryByWarehouse_throwsWhenWarehouseMissing() {
        // Arrange
        when(warehouseRepository.existsById(WAREHOUSE_ID)).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.getInventoryByWarehouse(WAREHOUSE_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(String.valueOf(WAREHOUSE_ID));

        verify(inventoryItemRepository, never()).findByWarehouseId(any());
    }

    @Test
    @DisplayName("getInventoryByWarehouse maps the warehouse's inventory items")
    void getInventoryByWarehouse_mapsItems() {
        // Arrange
        when(warehouseRepository.existsById(WAREHOUSE_ID)).thenReturn(true);
        when(inventoryItemRepository.findByWarehouseId(WAREHOUSE_ID))
                .thenReturn(List.of(inventoryItem(4, 4)));

        // Act
        List<InventoryItemResponse> responses = inventoryService.getInventoryByWarehouse(WAREHOUSE_ID);

        // Assert
        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().warehouseId()).isEqualTo(WAREHOUSE_ID);
        assertThat(responses.getFirst().availableQuantity()).isEqualTo(4);
        assertThat(responses.getFirst().lowStock()).isTrue();
    }

    @Test
    @DisplayName("getMovementHistory throws ResourceNotFoundException when the inventory item is missing")
    void getMovementHistory_throwsWhenInventoryItemMissing() {
        // Arrange
        when(inventoryItemRepository.existsById(INVENTORY_ITEM_ID)).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(() -> inventoryService.getMovementHistory(INVENTORY_ITEM_ID, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(String.valueOf(INVENTORY_ITEM_ID));

        verifyNoInteractions(stockMovementRepository);
    }

    @Test
    @DisplayName("getMovementHistory maps ledger entries in repository order")
    void getMovementHistory_mapsLedgerEntries() {
        // Arrange
        InventoryItem item = inventoryItem(10, 5);
        StockMovement newest = StockMovement.builder()
                .id(200L)
                .inventoryItem(item)
                .movementType(MovementType.OUTBOUND)
                .quantityDelta(-2)
                .balanceAfter(8)
                .referenceId("SO-2")
                .reason("sale")
                .createdAt(Instant.parse("2026-01-02T10:00:00Z"))
                .build();
        StockMovement oldest = StockMovement.builder()
                .id(100L)
                .inventoryItem(item)
                .movementType(MovementType.INBOUND)
                .quantityDelta(10)
                .balanceAfter(10)
                .referenceId("PO-1")
                .reason("restock")
                .createdAt(Instant.parse("2026-01-01T10:00:00Z"))
                .build();
        Pageable pageable = PageRequest.of(0, 20);
        when(inventoryItemRepository.existsById(INVENTORY_ITEM_ID)).thenReturn(true);
        when(stockMovementRepository.findByInventoryItemId(INVENTORY_ITEM_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(newest, oldest), pageable, 2));

        // Act
        Page<StockMovementResponse> responses = inventoryService.getMovementHistory(INVENTORY_ITEM_ID, pageable);

        // Assert
        assertThat(responses.getContent())
                .hasSize(2)
                .extracting(StockMovementResponse::id)
                .containsExactly(200L, 100L);
        assertThat(responses.getContent().getFirst().inventoryItemId()).isEqualTo(INVENTORY_ITEM_ID);
        assertThat(responses.getContent().getFirst().movementType()).isEqualTo(MovementType.OUTBOUND);
        assertThat(responses.getContent().getFirst().quantityDelta()).isEqualTo(-2);
        assertThat(responses.getContent().getFirst().balanceAfter()).isEqualTo(8);
        verify(stockMovementRepository).findByInventoryItemId(INVENTORY_ITEM_ID, pageable);
    }

    @Test
    @DisplayName("getLowStockItems maps low-stock repository results for an optional warehouse filter")
    void getLowStockItems_mapsFilteredPage() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(inventoryItemRepository.findLowStock(WAREHOUSE_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(inventoryItem(3, 5)), pageable, 1));

        // Act
        Page<InventoryItemResponse> responses = inventoryService.getLowStockItems(WAREHOUSE_ID, pageable);

        // Assert
        assertThat(responses.getContent()).hasSize(1);
        assertThat(responses.getContent().getFirst().lowStock()).isTrue();
        verify(inventoryItemRepository).findLowStock(WAREHOUSE_ID, pageable);
    }
}
