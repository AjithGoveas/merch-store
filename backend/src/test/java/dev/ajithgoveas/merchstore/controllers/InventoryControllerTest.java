package dev.ajithgoveas.merchstore.controllers;

import dev.ajithgoveas.merchstore.dto.request.StockMovementRequest;
import dev.ajithgoveas.merchstore.dto.response.InventoryItemResponse;
import dev.ajithgoveas.merchstore.dto.response.StockMovementResponse;
import dev.ajithgoveas.merchstore.entities.MovementType;
import dev.ajithgoveas.merchstore.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.exception.GlobalExceptionHandler;
import dev.ajithgoveas.merchstore.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.services.InventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InventoryController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("InventoryController MVC slice tests")
class InventoryControllerTest {

    private static final String VALID_MOVEMENT_JSON = """
            {
              "productId": 1,
              "warehouseId": 2,
              "movementType": "INBOUND",
              "quantity": 5,
              "reorderThreshold": 5,
              "referenceId": "PO-1001",
              "reason": "Initial stock receipt"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InventoryService inventoryService;

    private static StockMovementResponse movementResponse() {
        return new StockMovementResponse(
                1L, 10L, MovementType.INBOUND, 5, 5,
                "PO-1001", "Initial stock receipt",
                Instant.parse("2026-01-01T10:00:00Z")
        );
    }

    private static InventoryItemResponse inventoryItemResponse() {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        return new InventoryItemResponse(
                10L, 1L, "SKU-001", "Classic Tee",
                2L, "WH-EAST", "East Warehouse",
                5, 5, true, now, now
        );
    }

    // ------------------------------------------------------------------
    // Happy-path HTTP contract
    // ------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/inventory/movements returns 201 Created")
    void recordMovement_returnsCreated() throws Exception {
        // Arrange
        when(inventoryService.recordMovement(any(StockMovementRequest.class))).thenReturn(movementResponse());

        // Act + Assert
        mockMvc.perform(post("/api/v1/inventory/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_MOVEMENT_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.inventoryItemId").value(10))
                .andExpect(jsonPath("$.movementType").value("INBOUND"))
                .andExpect(jsonPath("$.quantityDelta").value(5))
                .andExpect(jsonPath("$.balanceAfter").value(5))
                .andExpect(jsonPath("$.referenceId").value("PO-1001"))
                .andExpect(jsonPath("$.reason").value("Initial stock receipt"));

        verify(inventoryService).recordMovement(any(StockMovementRequest.class));
    }

    @Test
    @DisplayName("GET /api/v1/inventory/product/{productId} returns 200 OK")
    void getInventoryByProduct_returnsOk() throws Exception {
        // Arrange
        when(inventoryService.getInventoryByProduct(1L)).thenReturn(List.of(inventoryItemResponse()));

        // Act + Assert
        mockMvc.perform(get("/api/v1/inventory/product/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].productId").value(1))
                .andExpect(jsonPath("$[0].productSku").value("SKU-001"))
                .andExpect(jsonPath("$[0].lowStock").value(true));

        verify(inventoryService).getInventoryByProduct(1L);
    }

    @Test
    @DisplayName("GET /api/v1/inventory/warehouse/{warehouseId} returns 200 OK")
    void getInventoryByWarehouse_returnsOk() throws Exception {
        // Arrange
        when(inventoryService.getInventoryByWarehouse(2L)).thenReturn(List.of(inventoryItemResponse()));

        // Act + Assert
        mockMvc.perform(get("/api/v1/inventory/warehouse/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].warehouseId").value(2))
                .andExpect(jsonPath("$[0].warehouseCode").value("WH-EAST"));

        verify(inventoryService).getInventoryByWarehouse(2L);
    }

    @Test
    @DisplayName("GET /api/v1/inventory/{inventoryItemId}/movements returns 200 OK with a page")
    void getMovementHistory_returnsOk() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(inventoryService.getMovementHistory(eq(10L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(movementResponse()), pageable, 1));

        // Act + Assert
        mockMvc.perform(get("/api/v1/inventory/10/movements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].inventoryItemId").value(10))
                .andExpect(jsonPath("$.content[0].movementType").value("INBOUND"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        verify(inventoryService).getMovementHistory(eq(10L), any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/v1/inventory/low-stock returns 200 OK with a page")
    void getLowStockItems_returnsOk() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(inventoryService.getLowStockItems(isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(inventoryItemResponse()), pageable, 1));

        // Act + Assert
        mockMvc.perform(get("/api/v1/inventory/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].lowStock").value(true))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        verify(inventoryService).getLowStockItems(isNull(), any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/v1/inventory/low-stock forwards an optional warehouseId filter")
    void getLowStockItems_forwardsWarehouseFilter() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(inventoryService.getLowStockItems(eq(2L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(inventoryItemResponse()), pageable, 1));

        // Act + Assert
        mockMvc.perform(get("/api/v1/inventory/low-stock").param("warehouseId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].warehouseId").value(2));

        verify(inventoryService).getLowStockItems(eq(2L), any(Pageable.class));
    }

    // ------------------------------------------------------------------
    // GlobalExceptionHandler
    // ------------------------------------------------------------------

    @Test
    @DisplayName("ResourceNotFoundException is rendered as 404 ProblemDetail")
    void resourceNotFound_isRenderedAsProblemDetail() throws Exception {
        // Arrange
        when(inventoryService.getInventoryByProduct(99L))
                .thenThrow(new ResourceNotFoundException("Product with ID '99' not found"));

        // Act + Assert
        mockMvc.perform(get("/api/v1/inventory/product/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.detail").value("Product with ID '99' not found"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("BusinessRuleException is rendered as 400 ProblemDetail")
    void businessRuleViolation_isRenderedAsProblemDetail() throws Exception {
        // Arrange
        when(inventoryService.recordMovement(any(StockMovementRequest.class)))
                .thenThrow(new BusinessRuleException("Cannot record stock movement for inactive warehouse 'WH-EAST'"));

        // Act + Assert
        mockMvc.perform(post("/api/v1/inventory/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_MOVEMENT_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Business Rule Violation"))
                .andExpect(jsonPath("$.detail")
                        .value("Cannot record stock movement for inactive warehouse 'WH-EAST'"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("Missing required movement fields are rendered as 400 ProblemDetail with an errors map")
    void missingRequiredFields_areRenderedWithErrorsMap() throws Exception {
        // Arrange
        String invalidJson = """
                {"productId": null, "warehouseId": null, "movementType": null, "quantity": null}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/v1/inventory/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors.productId").exists())
                .andExpect(jsonPath("$.errors.warehouseId").exists())
                .andExpect(jsonPath("$.errors.movementType").exists())
                .andExpect(jsonPath("$.errors.quantity").exists());

        verify(inventoryService, never()).recordMovement(any(StockMovementRequest.class));
    }

    @Test
    @DisplayName("An invalid INBOUND quantity is rejected by the @AssertTrue sign rule")
    void invalidSignRule_isRenderedWithErrorsMap() throws Exception {
        // Arrange
        String invalidJson = """
                {
                  "productId": 1,
                  "warehouseId": 2,
                  "movementType": "INBOUND",
                  "quantity": 0
                }
                """;

        // Act + Assert
        mockMvc.perform(post("/api/v1/inventory/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors").isNotEmpty());

        verify(inventoryService, never()).recordMovement(any(StockMovementRequest.class));
    }

    @Test
    @DisplayName("DataIntegrityViolationException is rendered as 409 ProblemDetail")
    void dataIntegrityViolation_isRenderedAsConflict() throws Exception {
        // Arrange
        when(inventoryService.recordMovement(any(StockMovementRequest.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate inventory item"));

        // Act + Assert
        mockMvc.perform(post("/api/v1/inventory/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_MOVEMENT_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Database Conflict"))
                .andExpect(jsonPath("$.detail")
                        .value("Operation violates database integrity or referential constraints"));
    }

    @Test
    @DisplayName("OptimisticLockingFailureException is rendered as 409 ProblemDetail")
    void optimisticLockingFailure_isRenderedAsConflict() throws Exception {
        // Arrange
        when(inventoryService.recordMovement(any(StockMovementRequest.class)))
                .thenThrow(new OptimisticLockingFailureException("stale version"));

        // Act + Assert
        mockMvc.perform(post("/api/v1/inventory/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_MOVEMENT_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Concurrent Update Conflict"));
    }
}
