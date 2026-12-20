package dev.ajithgoveas.merchstore.integration;

import dev.ajithgoveas.merchstore.TestcontainersConfiguration;
import dev.ajithgoveas.merchstore.inventory.api.StockMovementRequest;
import dev.ajithgoveas.merchstore.inventory.api.InventoryItemResponse;
import dev.ajithgoveas.merchstore.inventory.api.StockMovementResponse;
import dev.ajithgoveas.merchstore.inventory.domain.InventoryItem;
import dev.ajithgoveas.merchstore.inventory.domain.MovementType;
import dev.ajithgoveas.merchstore.product.domain.Product;
import dev.ajithgoveas.merchstore.inventory.domain.StockMovement;
import dev.ajithgoveas.merchstore.warehouse.domain.Warehouse;
import dev.ajithgoveas.merchstore.shared.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.inventory.domain.InventoryItemRepository;
import dev.ajithgoveas.merchstore.product.domain.ProductRepository;
import dev.ajithgoveas.merchstore.inventory.domain.StockMovementRepository;
import dev.ajithgoveas.merchstore.warehouse.domain.WarehouseRepository;
import dev.ajithgoveas.merchstore.inventory.service.InventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("Inventory concurrency and PostgreSQL integration tests")
class InventoryConcurrencyIT {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Test
    @DisplayName("concurrent OUTBOUND requests never oversell stock")
    void concurrentOutboundNeverOversells() throws Exception {
        Product product = createProduct();
        Warehouse warehouse = createWarehouse(true);

        inventoryService.recordMovement(new StockMovementRequest(
                product.getId(), warehouse.getId(), MovementType.INBOUND, 5, 5, "INIT-1", "initial stock"));

        int threads = 5;
        List<Future<StockMovementResponse>> futures = runConcurrently(threads, () ->
                inventoryService.recordMovement(new StockMovementRequest(
                        product.getId(), warehouse.getId(), MovementType.OUTBOUND, 2, null, "OUT-1", "sale")));

        int successes = 0;
        int insufficient = 0;
        List<Throwable> unexpected = new ArrayList<>();
        for (Future<StockMovementResponse> future : futures) {
            try {
                future.get();
                successes++;
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (cause instanceof BusinessRuleException && cause.getMessage().contains("Insufficient stock")) {
                    insufficient++;
                } else {
                    unexpected.add(cause);
                }
            }
        }

        assertThat(unexpected).isEmpty();
        assertThat(successes).isEqualTo(2);
        assertThat(insufficient).isEqualTo(3);

        InventoryItem item = inventoryItemRepository
                .findByProductIdAndWarehouseId(product.getId(), warehouse.getId())
                .orElseThrow();
        assertThat(item.getAvailableQuantity()).isEqualTo(1);

        List<StockMovement> movements = stockMovementRepository
                .findByInventoryItemId(item.getId(), PageRequest.of(0, 20))
                .getContent();
        assertThat(movements).hasSize(3);
        assertThat(movements.stream().filter(m -> m.getMovementType() == MovementType.INBOUND)).hasSize(1);
        assertThat(movements.stream().filter(m -> m.getMovementType() == MovementType.OUTBOUND)).hasSize(2);
    }

    @Test
    @DisplayName("concurrent first-time INBOUND does not corrupt stock or duplicate slots")
    void concurrentFirstTimeInboundDoesNotDuplicateSlots() throws Exception {
        Product product = createProduct();
        Warehouse warehouse = createWarehouse(true);

        int threads = 4;
        List<Future<StockMovementResponse>> futures = runConcurrently(threads, () ->
                inventoryService.recordMovement(new StockMovementRequest(
                        product.getId(), warehouse.getId(), MovementType.INBOUND, 10, 5, "INIT-2", "first stock")));

        int successes = 0;
        int conflicts = 0;
        List<Throwable> unexpected = new ArrayList<>();
        for (Future<StockMovementResponse> future : futures) {
            try {
                future.get();
                successes++;
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (cause instanceof DataIntegrityViolationException) {
                    conflicts++;
                } else {
                    unexpected.add(cause);
                }
            }
        }

        assertThat(unexpected).isEmpty();
        assertThat(successes).isGreaterThanOrEqualTo(1);
        assertThat(successes + conflicts).isEqualTo(threads);

        List<InventoryItem> slots = inventoryItemRepository.findByProductId(product.getId());
        assertThat(slots).hasSize(1);
        InventoryItem item = slots.getFirst();
        assertThat(item.getAvailableQuantity()).isEqualTo(10 * successes);
        assertThat(stockMovementRepository.findByInventoryItemId(item.getId(), PageRequest.of(0, 20)).getContent())
                .hasSize(successes);
    }

    @Test
    @DisplayName("low-stock query filters by threshold and warehouse and paginates against PostgreSQL")
    void lowStockQueryFiltersAndPaginates() {
        Warehouse warehouseA = createWarehouse(true);
        Warehouse warehouseB = createWarehouse(true);

        InventoryItem lowA = seedItem(createProduct(), warehouseA, 5, 5);
        InventoryItem lowA2 = seedItem(createProduct(), warehouseA, 2, 10);
        seedItem(createProduct(), warehouseA, 11, 10);
        InventoryItem lowA3 = seedItem(createProduct(), warehouseA, 0, 1);
        InventoryItem lowB = seedItem(createProduct(), warehouseB, 1, 3);
        seedItem(createProduct(), warehouseB, 4, 3);

        Page<InventoryItemResponse> firstPage = inventoryService.getLowStockItems(
                warehouseA.getId(), PageRequest.of(0, 2, Sort.by("id").ascending()));
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getContent()).extracting(InventoryItemResponse::id)
                .containsExactly(lowA.getId(), lowA2.getId());

        Page<InventoryItemResponse> secondPage = inventoryService.getLowStockItems(
                warehouseA.getId(), PageRequest.of(1, 2, Sort.by("id").ascending()));
        assertThat(secondPage.getContent()).singleElement()
                .extracting(InventoryItemResponse::id)
                .isEqualTo(lowA3.getId());

        Page<InventoryItemResponse> allMatching = inventoryService.getLowStockItems(
                null, PageRequest.of(0, 100, Sort.by("id").ascending()));
        assertThat(allMatching.getContent())
                .allMatch(InventoryItemResponse::lowStock)
                .extracting(InventoryItemResponse::id)
                .contains(lowA.getId(), lowA2.getId(), lowA3.getId(), lowB.getId());

        Page<InventoryItemResponse> warehouseAPage = inventoryService.getLowStockItems(
                warehouseA.getId(), PageRequest.of(0, 20, Sort.by("id").ascending()));
        assertThat(warehouseAPage.getTotalElements()).isEqualTo(3);
        assertThat(warehouseAPage.getContent())
                .allMatch(i -> i.warehouseId().equals(warehouseA.getId()));

        Page<InventoryItemResponse> warehouseBPage = inventoryService.getLowStockItems(
                warehouseB.getId(), PageRequest.of(0, 20, Sort.by("id").ascending()));
        assertThat(warehouseBPage.getTotalElements()).isEqualTo(1);
        assertThat(warehouseBPage.getContent().getFirst().id()).isEqualTo(lowB.getId());
    }

    private Product createProduct() {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return productRepository.save(Product.builder()
                .sku("SKU-" + suffix)
                .name("Test Product " + suffix)
                .description("Integration test product")
                .category("test")
                .unitPrice(new BigDecimal("10.00"))
                .build());
    }

    private Warehouse createWarehouse(boolean active) {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return warehouseRepository.save(Warehouse.builder()
                .code("WH-" + suffix)
                .name("Test Warehouse " + suffix)
                .location("Test City")
                .active(active)
                .build());
    }

    private InventoryItem seedItem(Product product, Warehouse warehouse, int available, int threshold) {
        return inventoryItemRepository.save(InventoryItem.builder()
                .product(product)
                .warehouse(warehouse)
                .availableQuantity(available)
                .reorderThreshold(threshold)
                .build());
    }

    private <T> List<Future<T>> runConcurrently(int threads, Callable<T> task) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return task.call();
            }));
        }
        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        return futures;
    }
}
