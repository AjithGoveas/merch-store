package dev.ajithgoveas.merchstore.warehouse.service;

import dev.ajithgoveas.merchstore.warehouse.api.WarehouseRequest;
import dev.ajithgoveas.merchstore.warehouse.api.WarehouseResponse;
import dev.ajithgoveas.merchstore.warehouse.domain.Warehouse;
import dev.ajithgoveas.merchstore.shared.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.shared.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.warehouse.domain.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WarehouseService {
    private final WarehouseRepository warehouseRepository;

    @Transactional
    public WarehouseResponse createWarehouse(WarehouseRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();

        if(!warehouseRepository.existsByCode(normalizedCode)) {
            Warehouse warehouse = Warehouse.builder()
                    .code(normalizedCode)
                    .name(request.name())
                    .location(request.location())
                    .active(request.active() != null ? request.active() : true)
                    .build();

            return WarehouseResponse.from(warehouseRepository.save(warehouse));
        } else {
            throw new BusinessRuleException("Warehouse with code '" + normalizedCode + "' already exists");
        }
    }

    public Page<WarehouseResponse> getAllWarehouses(boolean activeOnly, Pageable pageable) {
        Page<Warehouse> warehouses = activeOnly
                ? warehouseRepository.findByActiveTrue(pageable)
                : warehouseRepository.findAll(pageable);
        return warehouses.map(WarehouseResponse::from);
    }

    public WarehouseResponse getWarehouseById(Long id) {
        Warehouse warehouse = findWarehouseOrThrow(id);
        return WarehouseResponse.from(warehouse);

    }

    @Transactional
    public WarehouseResponse updateWarehouse(Long id, WarehouseRequest request) {
        Warehouse existing = findWarehouseOrThrow(id);
        String normalizedCode = request.code().trim().toUpperCase();

        if(!existing.getCode().equals(normalizedCode) && warehouseRepository.existsByCode(normalizedCode)) {
            throw new BusinessRuleException("Warehouse with code '" + normalizedCode + "' already exists");
        }

        existing.setCode(normalizedCode);
        existing.setName(request.name().trim());
        existing.setLocation(request.location());
        if (request.active() != null) {
            existing.setActive(request.active());
        }

        return WarehouseResponse.from(warehouseRepository.save(existing));
    }

    @Transactional
    public void deactivateWarehouse(Long id) {
        Warehouse existing = findWarehouseOrThrow(id);
        if(!existing.isActive()) {
            return;
        }
        existing.setActive(false);
        warehouseRepository.save(existing);
    }

    private Warehouse findWarehouseOrThrow(Long id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + id));
    }
}
