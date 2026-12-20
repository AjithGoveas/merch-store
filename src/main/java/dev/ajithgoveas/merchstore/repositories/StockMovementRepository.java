package dev.ajithgoveas.merchstore.repositories;

import dev.ajithgoveas.merchstore.entities.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    Page<StockMovement> findByInventoryItemId(Long inventoryItemId, Pageable pageable);
}
