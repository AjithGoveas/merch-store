package dev.ajithgoveas.merchstore.inventory.domain;

import dev.ajithgoveas.merchstore.product.domain.Product;
import dev.ajithgoveas.merchstore.shared.domain.BaseAuditEntity;
import dev.ajithgoveas.merchstore.warehouse.domain.Warehouse;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity
@Table(
        name = "inventory_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_inventory_product_warehouse",
                columnNames = {"product_id", "warehouse_id"}
        ),
        indexes = {
                @Index(name = "idx_inventory_warehouse_id", columnList = "warehouse_id")
        }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InventoryItem extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @NotNull(message = "Available quantity is required")
    @Min(value = 0, message = "Available quantity must be greater than or equal to 0")
    @Builder.Default
    @Column(nullable = false, columnDefinition = "integer default 0")
    private Integer availableQuantity = 0;

    @NotNull(message = "Reorder threshold is required")
    @Min(value = 0, message = "Reorder threshold must be greater than or equal to 0")
    @Builder.Default
    @Column(nullable = false, columnDefinition = "integer default 10")
    private Integer reorderThreshold = 10;

    // Relations
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;
}
