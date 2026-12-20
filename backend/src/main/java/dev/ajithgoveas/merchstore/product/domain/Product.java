package dev.ajithgoveas.merchstore.product.domain;

import dev.ajithgoveas.merchstore.shared.domain.BaseAuditEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Product extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "SKU is required")
    @Column(nullable = false, unique = true, length = 64)
    private String sku;

    @NotBlank(message = "Product name is required")
    @Column(nullable = false)
    private String name;

    private String description;
    private String category;

    @NotNull(message = "Unit Price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Unit Price must be greater than 0.0")
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

}
