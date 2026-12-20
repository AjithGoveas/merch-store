package dev.ajithgoveas.merchstore.product.service;

import dev.ajithgoveas.merchstore.product.api.ProductRequest;
import dev.ajithgoveas.merchstore.product.api.ProductResponse;
import dev.ajithgoveas.merchstore.product.domain.Product;
import dev.ajithgoveas.merchstore.shared.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.shared.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.product.domain.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        String normalizedSku = request.sku().trim().toUpperCase();

        if (productRepository.existsBySku(normalizedSku)) {
            throw new BusinessRuleException("Product with SKU '" + normalizedSku + "' already exists");
        }

        Product product = Product.builder()
                .sku(normalizedSku)
                .name(request.name().trim())
                .description(request.description())
                .category(request.category())
                .unitPrice(request.unitPrice())
                .build();

        return ProductResponse.from(productRepository.save(product));
    }

    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable).map(ProductResponse::from);
    }

    public ProductResponse getProductById(Long id) {
        Product product = findProductOrThrow(id);
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product existing = findProductOrThrow(id);
        String normalizedSku = request.sku().trim().toUpperCase();

        if (!existing.getSku().equals(normalizedSku) && productRepository.existsBySku(normalizedSku)) {
            throw new BusinessRuleException("Product with SKU '" + normalizedSku + "' already exists");
        }

        existing.setSku(normalizedSku);
        existing.setName(request.name());
        existing.setDescription(request.description());
        existing.setCategory(request.category());
        existing.setUnitPrice(request.unitPrice());

        return ProductResponse.from(productRepository.save(existing));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product existing = findProductOrThrow(id);
        productRepository.delete(existing);
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }
}