package dev.ajithgoveas.merchstore.controllers;

import dev.ajithgoveas.merchstore.dto.request.WarehouseRequest;
import dev.ajithgoveas.merchstore.dto.response.WarehouseResponse;
import dev.ajithgoveas.merchstore.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.exception.GlobalExceptionHandler;
import dev.ajithgoveas.merchstore.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.services.WarehouseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WarehouseController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("WarehouseController MVC slice tests")
class WarehouseControllerTest {

    private static final String VALID_WAREHOUSE_JSON = """
            {
              "code": "WH-EAST",
              "name": "East Warehouse",
              "location": "New York",
              "active": true
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WarehouseService warehouseService;

    private static WarehouseResponse warehouseResponse() {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        return new WarehouseResponse(1L, "WH-EAST", "East Warehouse", "New York", true, now, now);
    }

    // ------------------------------------------------------------------
    // Happy-path HTTP contract
    // ------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/warehouses returns 201 Created")
    void createWarehouse_returnsCreated() throws Exception {
        // Arrange
        when(warehouseService.createWarehouse(any(WarehouseRequest.class))).thenReturn(warehouseResponse());

        // Act + Assert
        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_WAREHOUSE_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("WH-EAST"))
                .andExpect(jsonPath("$.name").value("East Warehouse"))
                .andExpect(jsonPath("$.location").value("New York"))
                .andExpect(jsonPath("$.active").value(true));

        verify(warehouseService).createWarehouse(any(WarehouseRequest.class));
    }

    @Test
    @DisplayName("GET /api/v1/warehouses defaults to activeOnly=false")
    void getAllWarehouses_defaultsToAll() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(warehouseService.getAllWarehouses(eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(warehouseResponse()), pageable, 1));

        // Act + Assert
        mockMvc.perform(get("/api/v1/warehouses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].code").value("WH-EAST"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        verify(warehouseService).getAllWarehouses(eq(false), any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/v1/warehouses?activeOnly=true forwards the flag")
    void getAllWarehouses_activeOnlyForwardsFlag() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(warehouseService.getAllWarehouses(eq(true), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(warehouseResponse()), pageable, 1));

        // Act + Assert
        mockMvc.perform(get("/api/v1/warehouses").param("activeOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].active").value(true));

        verify(warehouseService).getAllWarehouses(eq(true), any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/v1/warehouses/{id} returns 200 OK")
    void getWarehouseById_returnsOk() throws Exception {
        // Arrange
        when(warehouseService.getWarehouseById(1L)).thenReturn(warehouseResponse());

        // Act + Assert
        mockMvc.perform(get("/api/v1/warehouses/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("WH-EAST"));

        verify(warehouseService).getWarehouseById(1L);
    }

    @Test
    @DisplayName("PUT /api/v1/warehouses/{id} returns 200 OK")
    void updateWarehouse_returnsOk() throws Exception {
        // Arrange
        when(warehouseService.updateWarehouse(eq(1L), any(WarehouseRequest.class)))
                .thenReturn(warehouseResponse());

        // Act + Assert
        mockMvc.perform(put("/api/v1/warehouses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_WAREHOUSE_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("WH-EAST"));

        verify(warehouseService).updateWarehouse(eq(1L), any(WarehouseRequest.class));
    }

    @Test
    @DisplayName("PATCH /api/v1/warehouses/{id}/deactivate returns 204 No Content")
    void deactivateWarehouse_returnsNoContent() throws Exception {
        // Act + Assert
        mockMvc.perform(patch("/api/v1/warehouses/1/deactivate"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(warehouseService).deactivateWarehouse(1L);
    }

    // ------------------------------------------------------------------
    // GlobalExceptionHandler
    // ------------------------------------------------------------------

    @Test
    @DisplayName("ResourceNotFoundException is rendered as 404 ProblemDetail")
    void resourceNotFound_isRenderedAsProblemDetail() throws Exception {
        // Arrange
        when(warehouseService.getWarehouseById(99L))
                .thenThrow(new ResourceNotFoundException("Warehouse not found with id: 99"));

        // Act + Assert
        mockMvc.perform(get("/api/v1/warehouses/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.detail").value("Warehouse not found with id: 99"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("BusinessRuleException is rendered as 400 ProblemDetail")
    void businessRuleViolation_isRenderedAsProblemDetail() throws Exception {
        // Arrange
        when(warehouseService.createWarehouse(any(WarehouseRequest.class)))
                .thenThrow(new BusinessRuleException("Warehouse with code 'WH-EAST' already exists"));

        // Act + Assert
        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_WAREHOUSE_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Business Rule Violation"))
                .andExpect(jsonPath("$.detail").value("Warehouse with code 'WH-EAST' already exists"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("Invalid request body is rendered as 400 ProblemDetail with an errors map")
    void invalidRequestBody_isRenderedWithErrorsMap() throws Exception {
        // Arrange
        String invalidJson = """
                {"code": "", "name": "", "location": ""}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors.code").exists())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.location").exists());

        verify(warehouseService, never()).createWarehouse(any(WarehouseRequest.class));
    }

    @Test
    @DisplayName("DataIntegrityViolationException is rendered as 409 ProblemDetail")
    void dataIntegrityViolation_isRenderedAsConflict() throws Exception {
        // Arrange
        when(warehouseService.createWarehouse(any(WarehouseRequest.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate code"));

        // Act + Assert
        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_WAREHOUSE_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Database Conflict"))
                .andExpect(jsonPath("$.detail")
                        .value("Operation violates database integrity or referential constraints"));
    }
}
