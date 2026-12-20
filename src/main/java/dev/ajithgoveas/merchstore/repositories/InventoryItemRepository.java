package dev.ajithgoveas.merchstore.repositories;

import dev.ajithgoveas.merchstore.entities.InventoryItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    Optional<InventoryItem> findByProductIdAndWarehouseId(Long productId, Long warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItem i WHERE i.product.id = :productId AND i.warehouse.id = :warehouseId")
    Optional<InventoryItem> findByProductIdAndWarehouseIdForUpdate(
            @Param("productId") Long productId,
            @Param("warehouseId") Long warehouseId
    );

    @EntityGraph(attributePaths = {"product", "warehouse"})
    List<InventoryItem> findByProductId(Long productId);

    @EntityGraph(attributePaths = {"product", "warehouse"})
    List<InventoryItem> findByWarehouseId(Long warehouseId);

    @EntityGraph(attributePaths = {"product", "warehouse"})
    @Query("""
            SELECT i FROM InventoryItem i
            WHERE i.availableQuantity <= i.reorderThreshold
              AND (:warehouseId IS NULL OR i.warehouse.id = :warehouseId)
            """)
    Page<InventoryItem> findLowStock(@Param("warehouseId") Long warehouseId, Pageable pageable);
}
