package dev.ajithgoveas.merchstore.controllers;

import dev.ajithgoveas.merchstore.dto.request.ProductRequest;
import dev.ajithgoveas.merchstore.dto.response.ProductResponse;
import dev.ajithgoveas.merchstore.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.exception.GlobalExceptionHandler;
import dev.ajithgoveas.merchstore.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.services.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProductController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("ProductController MVC slice tests")
class ProductControllerTest {

    private static final String VALID_PRODUCT_JSON = """
            {
              "sku": "SKU-001",
              "name": "Classic Tee",
              "description": "100% cotton",
              "category": "apparel",
              "unitPrice": 19.99
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private static ProductResponse productResponse() {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        return new ProductResponse(
                1L, "SKU-001", "Classic Tee", "100% cotton", "apparel",
                new BigDecimal("19.99"), now, now
        );
    }

    // ------------------------------------------------------------------
    // Happy-path HTTP contract
    // ------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/products returns 201 Created with the created product")
    void createProduct_returnsCreated() throws Exception {
        // Arrange
        when(productService.createProduct(any(ProductRequest.class))).thenReturn(productResponse());

        // Act + Assert
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sku").value("SKU-001"))
                .andExpect(jsonPath("$.name").value("Classic Tee"))
                .andExpect(jsonPath("$.unitPrice").value(19.99));

        verify(productService).createProduct(any(ProductRequest.class));
    }

    @Test
    @DisplayName("GET /api/v1/products returns 200 OK with a page")
    void getAllProducts_returnsOk() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(productService.getAllProducts(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(productResponse()), pageable, 1));

        // Act + Assert
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].sku").value("SKU-001"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        verify(productService).getAllProducts(any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/v1/products?sort=nonexistent returns 400 ProblemDetail")
    void getAllProducts_invalidSortReturnsBadRequest() throws Exception {
        // Arrange
        when(productService.getAllProducts(any(Pageable.class)))
                .thenThrow(new InvalidDataAccessApiUsageException("No property 'nonexistent' found"));

        // Act + Assert
        mockMvc.perform(get("/api/v1/products").param("sort", "nonexistent"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Invalid Sort or Query Parameter"))
                .andExpect(jsonPath("$.detail").value("No property 'nonexistent' found"));
    }

    @Test
    @DisplayName("GET /api/v1/products/{id} returns 200 OK")
    void getProductById_returnsOk() throws Exception {
        // Arrange
        when(productService.getProductById(1L)).thenReturn(productResponse());

        // Act + Assert
        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sku").value("SKU-001"));

        verify(productService).getProductById(1L);
    }

    @Test
    @DisplayName("PUT /api/v1/products/{id} returns 200 OK")
    void updateProduct_returnsOk() throws Exception {
        // Arrange
        when(productService.updateProduct(eq(1L), any(ProductRequest.class)))
                .thenReturn(productResponse());

        // Act + Assert
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sku").value("SKU-001"));

        verify(productService).updateProduct(eq(1L), any(ProductRequest.class));
    }

    @Test
    @DisplayName("DELETE /api/v1/products/{id} returns 204 No Content")
    void deleteProduct_returnsNoContent() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(productService).deleteProduct(1L);
    }

    // ------------------------------------------------------------------
    // GlobalExceptionHandler
    // ------------------------------------------------------------------

    @Test
    @DisplayName("ResourceNotFoundException is rendered as 404 ProblemDetail")
    void resourceNotFound_isRenderedAsProblemDetail() throws Exception {
        // Arrange
        when(productService.getProductById(99L))
                .thenThrow(new ResourceNotFoundException("Product not found with id: 99"));

        // Act + Assert
        mockMvc.perform(get("/api/v1/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.detail").value("Product not found with id: 99"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("BusinessRuleException is rendered as 400 ProblemDetail")
    void businessRuleViolation_isRenderedAsProblemDetail() throws Exception {
        // Arrange
        when(productService.createProduct(any(ProductRequest.class)))
                .thenThrow(new BusinessRuleException("Product with SKU 'SKU-001' already exists"));

        // Act + Assert
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Business Rule Violation"))
                .andExpect(jsonPath("$.detail").value("Product with SKU 'SKU-001' already exists"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("Invalid request body is rendered as 400 ProblemDetail with an errors map")
    void invalidRequestBody_isRenderedWithErrorsMap() throws Exception {
        // Arrange
        String invalidJson = """
                {"sku": "", "name": "", "unitPrice": null}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors.sku").exists())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.unitPrice").exists());

        verify(productService, never()).createProduct(any(ProductRequest.class));
    }

    @Test
    @DisplayName("DataIntegrityViolationException is rendered as 409 ProblemDetail")
    void dataIntegrityViolation_isRenderedAsConflict() throws Exception {
        // Arrange
        when(productService.createProduct(any(ProductRequest.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate sku"));

        // Act + Assert
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PRODUCT_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Database Conflict"))
                .andExpect(jsonPath("$.detail")
                        .value("Operation violates database integrity or referential constraints"));
    }
}
