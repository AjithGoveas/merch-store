package dev.ajithgoveas.merchstore.product.service;

import dev.ajithgoveas.merchstore.product.api.ProductRequest;
import dev.ajithgoveas.merchstore.product.api.ProductResponse;
import dev.ajithgoveas.merchstore.product.domain.Product;
import dev.ajithgoveas.merchstore.shared.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.shared.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.product.domain.ProductRepository;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService unit tests")
class ProductServiceTest {

    private static final BigDecimal UNIT_PRICE = new BigDecimal("19.99");

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private static ProductRequest productRequest(String sku, String name) {
        return new ProductRequest(sku, name, "A description", "apparel", UNIT_PRICE);
    }

    private static Product product(Long id, String sku, String name) {
        return Product.builder()
                .id(id)
                .sku(sku)
                .name(name)
                .description("A description")
                .category("apparel")
                .unitPrice(UNIT_PRICE)
                .build();
    }

    private void stubSaveReturningArgument() {
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    // ------------------------------------------------------------------
    // Creation
    // ------------------------------------------------------------------

    @Test
    @DisplayName("createProduct normalizes SKU (trim + uppercase) and trims name")
    void createProduct_normalizesSkuAndName() {
        // Arrange
        ProductRequest request = productRequest("  sku-001  ", "  Classic Tee  ");
        when(productRepository.existsBySku("SKU-001")).thenReturn(false);
        stubSaveReturningArgument();

        // Act
        ProductResponse response = productService.createProduct(request);

        // Assert
        assertThat(response.sku()).isEqualTo("SKU-001");
        assertThat(response.name()).isEqualTo("Classic Tee");

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getSku()).isEqualTo("SKU-001");
        assertThat(captor.getValue().getName()).isEqualTo("Classic Tee");
        verify(productRepository).existsBySku("SKU-001");
    }

    @Test
    @DisplayName("createProduct rejects a duplicate after normalizing the SKU")
    void createProduct_rejectsDuplicateNormalizedSku() {
        // Arrange
        ProductRequest request = productRequest("  dup-sku  ", "Duplicate");
        when(productRepository.existsBySku("DUP-SKU")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("DUP-SKU");

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("createProduct persists all supplied fields")
    void createProduct_persistsAllFields() {
        // Arrange
        ProductRequest request = productRequest("sku-100", "Hoodie");
        when(productRepository.existsBySku("SKU-100")).thenReturn(false);
        stubSaveReturningArgument();

        // Act
        ProductResponse response = productService.createProduct(request);

        // Assert
        assertThat(response.description()).isEqualTo("A description");
        assertThat(response.category()).isEqualTo("apparel");
        assertThat(response.unitPrice()).isEqualByComparingTo(UNIT_PRICE);
    }

    // ------------------------------------------------------------------
    // Reads
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getAllProducts maps a populated result set")
    void getAllProducts_returnsMappedProducts() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(productRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(
                product(1L, "SKU-1", "Tee"),
                product(2L, "SKU-2", "Cap")
        ), pageable, 2));

        // Act
        Page<ProductResponse> responses = productService.getAllProducts(pageable);

        // Assert
        assertThat(responses.getContent())
                .hasSize(2)
                .extracting(ProductResponse::sku)
                .containsExactly("SKU-1", "SKU-2");
        assertThat(responses.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("getAllProducts returns an empty page when no products exist")
    void getAllProducts_returnsEmptyList() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(productRepository.findAll(pageable)).thenReturn(Page.empty(pageable));

        // Act
        Page<ProductResponse> responses = productService.getAllProducts(pageable);

        // Assert
        assertThat(responses).isEmpty();
    }

    @Test
    @DisplayName("getProductById returns the mapped product when found")
    void getProductById_returnsProductWhenFound() {
        // Arrange
        when(productRepository.findById(1L)).thenReturn(Optional.of(product(1L, "SKU-1", "Tee")));

        // Act
        ProductResponse response = productService.getProductById(1L);

        // Assert
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.sku()).isEqualTo("SKU-1");
        assertThat(response.name()).isEqualTo("Tee");
    }

    @Test
    @DisplayName("getProductById throws ResourceNotFoundException when missing")
    void getProductById_throwsWhenMissing() {
        // Arrange
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ------------------------------------------------------------------
    // Updates
    // ------------------------------------------------------------------

    @Test
    @DisplayName("updateProduct allows keeping the same SKU without a duplicate check")
    void updateProduct_sameSkuDoesNotTriggerDuplicateCheck() {
        // Arrange
        Product existing = product(1L, "SKU-1", "Old Name");
        ProductRequest request = productRequest("  sku-1  ", "New Name");
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSaveReturningArgument();

        // Act
        ProductResponse response = productService.updateProduct(1L, request);

        // Assert
        assertThat(response.sku()).isEqualTo("SKU-1");
        assertThat(response.name()).isEqualTo("New Name");
        verify(productRepository, never()).existsBySku(anyString());
        verify(productRepository).save(existing);
    }

    @Test
    @DisplayName("updateProduct rejects changing to another product's SKU")
    void updateProduct_rejectsSkuOwnedByAnotherProduct() {
        // Arrange
        Product existing = product(1L, "SKU-1", "Tee");
        ProductRequest request = productRequest("SKU-2", "Tee");
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.existsBySku("SKU-2")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> productService.updateProduct(1L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("SKU-2");

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("updateProduct throws ResourceNotFoundException for an unknown id")
    void updateProduct_throwsWhenProductMissing() {
        // Arrange
        ProductRequest request = productRequest("SKU-1", "Tee");
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productService.updateProduct(99L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(productRepository, never()).save(any(Product.class));
    }

    // ------------------------------------------------------------------
    // Deletion
    // ------------------------------------------------------------------

    @Test
    @DisplayName("deleteProduct deletes an existing product")
    void deleteProduct_deletesExistingProduct() {
        // Arrange
        Product existing = product(1L, "SKU-1", "Tee");
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));

        // Act
        productService.deleteProduct(1L);

        // Assert
        verify(productRepository).delete(existing);
    }

    @Test
    @DisplayName("deleteProduct throws ResourceNotFoundException for an unknown id")
    void deleteProduct_throwsWhenProductMissing() {
        // Arrange
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> productService.deleteProduct(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(productRepository, never()).delete(any(Product.class));
    }
}
