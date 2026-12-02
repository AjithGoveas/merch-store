package dev.ajithgoveas.merchstore.services;

import dev.ajithgoveas.merchstore.dto.request.WarehouseRequest;
import dev.ajithgoveas.merchstore.dto.response.WarehouseResponse;
import dev.ajithgoveas.merchstore.entities.Warehouse;
import dev.ajithgoveas.merchstore.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.repositories.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    public List<WarehouseResponse> getAllWarehouses(boolean activeOnly) {
        if(activeOnly) {
            return warehouseRepository.findByActiveTrue().stream()
                    .map(WarehouseResponse::from)
                    .toList();
        } else {
            return warehouseRepository.findAll().stream()
                    .map(WarehouseResponse::from)
                    .toList();
        }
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
