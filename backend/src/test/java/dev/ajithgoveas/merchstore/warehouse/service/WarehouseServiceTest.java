package dev.ajithgoveas.merchstore.warehouse.service;

import dev.ajithgoveas.merchstore.warehouse.api.WarehouseRequest;
import dev.ajithgoveas.merchstore.warehouse.api.WarehouseResponse;
import dev.ajithgoveas.merchstore.warehouse.domain.Warehouse;
import dev.ajithgoveas.merchstore.shared.exception.BusinessRuleException;
import dev.ajithgoveas.merchstore.shared.exception.ResourceNotFoundException;
import dev.ajithgoveas.merchstore.warehouse.domain.WarehouseRepository;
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
@DisplayName("WarehouseService unit tests")
class WarehouseServiceTest {

    @Mock
    private WarehouseRepository warehouseRepository;

    @InjectMocks
    private WarehouseService warehouseService;

    private static WarehouseRequest warehouseRequest(String code, Boolean active) {
        return new WarehouseRequest(code, "Main Warehouse", "New York", active);
    }

    private static Warehouse warehouse(Long id, String code, boolean active) {
        return Warehouse.builder()
                .id(id)
                .code(code)
                .name("Main Warehouse")
                .location("New York")
                .active(active)
                .build();
    }

    private void stubSaveReturningArgument() {
        when(warehouseRepository.save(any(Warehouse.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    // ------------------------------------------------------------------
    // Creation
    // ------------------------------------------------------------------

    @Test
    @DisplayName("createWarehouse normalizes code (trim + uppercase)")
    void createWarehouse_normalizesCode() {
        // Arrange
        WarehouseRequest request = warehouseRequest("  wh-east  ", true);
        when(warehouseRepository.existsByCode("WH-EAST")).thenReturn(false);
        stubSaveReturningArgument();

        // Act
        WarehouseResponse response = warehouseService.createWarehouse(request);

        // Assert
        assertThat(response.code()).isEqualTo("WH-EAST");
        verify(warehouseRepository).existsByCode("WH-EAST");
    }

    @Test
    @DisplayName("createWarehouse defaults active to true when the request value is null")
    void createWarehouse_defaultsActiveToTrue() {
        // Arrange
        WarehouseRequest request = warehouseRequest("WH-EAST", null);
        when(warehouseRepository.existsByCode("WH-EAST")).thenReturn(false);
        stubSaveReturningArgument();

        // Act
        WarehouseResponse response = warehouseService.createWarehouse(request);

        // Assert
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("createWarehouse respects an explicit active = false")
    void createWarehouse_respectsExplicitInactive() {
        // Arrange
        WarehouseRequest request = warehouseRequest("WH-EAST", false);
        when(warehouseRepository.existsByCode("WH-EAST")).thenReturn(false);
        stubSaveReturningArgument();

        // Act
        WarehouseResponse response = warehouseService.createWarehouse(request);

        // Assert
        assertThat(response.active()).isFalse();
    }

    @Test
    @DisplayName("createWarehouse rejects a duplicate after normalizing the code")
    void createWarehouse_rejectsDuplicateNormalizedCode() {
        // Arrange
        WarehouseRequest request = warehouseRequest("  dup  ", true);
        when(warehouseRepository.existsByCode("DUP")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> warehouseService.createWarehouse(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("DUP");

        verify(warehouseRepository, never()).save(any(Warehouse.class));
    }

    // ------------------------------------------------------------------
    // Reads
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getAllWarehouses(true) uses the active-only query")
    void getAllWarehouses_activeOnly_usesActiveQuery() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(warehouseRepository.findByActiveTrue(pageable))
                .thenReturn(new PageImpl<>(List.of(warehouse(1L, "WH-1", true)), pageable, 1));

        // Act
        Page<WarehouseResponse> responses = warehouseService.getAllWarehouses(true, pageable);

        // Assert
        assertThat(responses.getContent()).hasSize(1);
        assertThat(responses.getContent().getFirst().active()).isTrue();
        verify(warehouseRepository).findByActiveTrue(pageable);
        verify(warehouseRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("getAllWarehouses(false) fetches every warehouse")
    void getAllWarehouses_all_usesFindAll() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        when(warehouseRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(
                warehouse(1L, "WH-1", true),
                warehouse(2L, "WH-2", false)
        ), pageable, 2));

        // Act
        Page<WarehouseResponse> responses = warehouseService.getAllWarehouses(false, pageable);

        // Assert
        assertThat(responses.getContent()).hasSize(2);
        verify(warehouseRepository).findAll(pageable);
        verify(warehouseRepository, never()).findByActiveTrue(any(Pageable.class));
    }

    @Test
    @DisplayName("getWarehouseById returns the mapped warehouse when found")
    void getWarehouseById_returnsWarehouseWhenFound() {
        // Arrange
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(warehouse(1L, "WH-1", true)));

        // Act
        WarehouseResponse response = warehouseService.getWarehouseById(1L);

        // Assert
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.code()).isEqualTo("WH-1");
        assertThat(response.name()).isEqualTo("Main Warehouse");
        assertThat(response.location()).isEqualTo("New York");
    }

    @Test
    @DisplayName("getWarehouseById throws ResourceNotFoundException when missing")
    void getWarehouseById_throwsWhenMissing() {
        // Arrange
        when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> warehouseService.getWarehouseById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ------------------------------------------------------------------
    // Updates
    // ------------------------------------------------------------------

    @Test
    @DisplayName("updateWarehouse allows keeping the same code without a duplicate check")
    void updateWarehouse_sameCodeDoesNotTriggerDuplicateCheck() {
        // Arrange
        Warehouse existing = warehouse(1L, "WH-1", true);
        WarehouseRequest request = warehouseRequest("  wh-1  ", true);
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSaveReturningArgument();

        // Act
        WarehouseResponse response = warehouseService.updateWarehouse(1L, request);

        // Assert
        assertThat(response.code()).isEqualTo("WH-1");
        verify(warehouseRepository, never()).existsByCode(anyString());
        verify(warehouseRepository).save(existing);
    }

    @Test
    @DisplayName("updateWarehouse rejects changing to an existing code")
    void updateWarehouse_rejectsCodeOwnedByAnotherWarehouse() {
        // Arrange
        Warehouse existing = warehouse(1L, "WH-1", true);
        WarehouseRequest request = warehouseRequest("WH-2", true);
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(warehouseRepository.existsByCode("WH-2")).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> warehouseService.updateWarehouse(1L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("WH-2");

        verify(warehouseRepository, never()).save(any(Warehouse.class));
    }

    @Test
    @DisplayName("updateWarehouse changes active when a non-null value is supplied")
    void updateWarehouse_updatesActiveWhenNonNull() {
        // Arrange
        Warehouse existing = warehouse(1L, "WH-1", true);
        WarehouseRequest request = warehouseRequest("WH-1", false);
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSaveReturningArgument();

        // Act
        WarehouseResponse response = warehouseService.updateWarehouse(1L, request);

        // Assert
        assertThat(response.active()).isFalse();
        assertThat(existing.isActive()).isFalse();
    }

    @Test
    @DisplayName("updateWarehouse preserves the existing active flag when the request value is null")
    void updateWarehouse_preservesActiveWhenNull() {
        // Arrange
        Warehouse existing = warehouse(1L, "WH-1", false);
        WarehouseRequest request = warehouseRequest("WH-1", null);
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSaveReturningArgument();

        // Act
        WarehouseResponse response = warehouseService.updateWarehouse(1L, request);

        // Assert
        assertThat(response.active())
                .as("a null active value must not reactivate an inactive warehouse")
                .isFalse();
    }

    // ------------------------------------------------------------------
    // Deactivation
    // ------------------------------------------------------------------

    @Test
    @DisplayName("deactivateWarehouse soft-deactivates without deleting")
    void deactivateWarehouse_softDeactivates() {
        // Arrange
        Warehouse existing = warehouse(1L, "WH-1", true);
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubSaveReturningArgument();

        // Act
        warehouseService.deactivateWarehouse(1L);

        // Assert
        ArgumentCaptor<Warehouse> captor = ArgumentCaptor.forClass(Warehouse.class);
        verify(warehouseRepository).save(captor.capture());
        assertThat(captor.getValue().isActive()).isFalse();
        assertThat(captor.getValue().getId()).isEqualTo(1L);
        verify(warehouseRepository, never()).delete(any(Warehouse.class));
    }

    @Test
    @DisplayName("deactivateWarehouse is idempotent when already inactive")
    void deactivateWarehouse_isIdempotent() {
        // Arrange
        Warehouse existing = warehouse(1L, "WH-1", false);
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(existing));

        // Act
        warehouseService.deactivateWarehouse(1L);

        // Assert
        assertThat(existing.isActive()).isFalse();
        verify(warehouseRepository, never()).save(any(Warehouse.class));
        verify(warehouseRepository, never()).delete(any(Warehouse.class));
    }

    @Test
    @DisplayName("deactivateWarehouse throws ResourceNotFoundException for an unknown id")
    void deactivateWarehouse_throwsWhenMissing() {
        // Arrange
        when(warehouseRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> warehouseService.deactivateWarehouse(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(warehouseRepository, never()).save(any(Warehouse.class));
    }
}
