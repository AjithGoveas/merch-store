package dev.ajithgoveas.merchstore.repositories;

import dev.ajithgoveas.merchstore.entities.InventoryItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    Optional<InventoryItem> findByProductIdAndWarehouseId(Long productId, Long warehouseId);

    @EntityGraph(attributePaths = {"product", "warehouse"})
    List<InventoryItem> findByProductId(Long productId);

    @EntityGraph(attributePaths = {"product", "warehouse"})
    List<InventoryItem> findByWarehouseId(Long warehouseId);
}
