package dev.ajithgoveas.merchstore.dto;

import dev.ajithgoveas.merchstore.dto.request.StockMovementRequest;
import dev.ajithgoveas.merchstore.entities.MovementType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("StockMovementRequest bean validation")
class StockMovementRequestValidationTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    private static final String QUANTITY_RULE_MESSAGE =
            "Quantity must be positive for INBOUND/OUTBOUND and non-zero for ADJUSTMENT";

    private static StockMovementRequest validRequest() {
        return new StockMovementRequest(
                1L,
                2L,
                MovementType.INBOUND,
                5,
                10,
                "PO-1001",
                "Initial stock receipt"
        );
    }

    private static Set<ConstraintViolation<StockMovementRequest>> violationsOf(StockMovementRequest request) {
        return VALIDATOR.validate(request);
    }

    private static StockMovementRequest withMovement(MovementType type, int quantity) {
        return new StockMovementRequest(1L, 2L, type, quantity, 10, "PO-1001", "reason");
    }

    // ------------------------------------------------------------------
    // Baseline
    // ------------------------------------------------------------------

    @Test
    @DisplayName("a fully populated request has no violations")
    void validRequest_hasNoViolations() {
        assertThat(violationsOf(validRequest())).isEmpty();
    }

    @Test
    @DisplayName("reorderThreshold may be null")
    void nullReorderThreshold_isAllowed() {
        StockMovementRequest request = new StockMovementRequest(
                1L, 2L, MovementType.INBOUND, 5, null, "PO-1001", "reason");

        assertThat(violationsOf(request)).isEmpty();
    }

    // ------------------------------------------------------------------
    // Required fields
    // ------------------------------------------------------------------

    @Test
    @DisplayName("null productId is rejected")
    void nullProductId_isRejected() {
        StockMovementRequest request = new StockMovementRequest(
                null, 2L, MovementType.INBOUND, 5, 10, "PO-1001", "reason");

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("productId");
    }

    @Test
    @DisplayName("null warehouseId is rejected")
    void nullWarehouseId_isRejected() {
        StockMovementRequest request = new StockMovementRequest(
                1L, null, MovementType.INBOUND, 5, 10, "PO-1001", "reason");

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("warehouseId");
    }

    @Test
    @DisplayName("null movementType is rejected")
    void nullMovementType_isRejected() {
        StockMovementRequest request = new StockMovementRequest(
                1L, 2L, null, 5, 10, "PO-1001", "reason");

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("movementType");
    }

    @Test
    @DisplayName("null quantity is rejected")
    void nullQuantity_isRejected() {
        StockMovementRequest request = new StockMovementRequest(
                1L, 2L, MovementType.INBOUND, null, 10, "PO-1001", "reason");

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("quantity");
    }

    // ------------------------------------------------------------------
    // Field constraints
    // ------------------------------------------------------------------

    @Test
    @DisplayName("negative reorderThreshold is rejected")
    void negativeReorderThreshold_isRejected() {
        StockMovementRequest request = new StockMovementRequest(
                1L, 2L, MovementType.INBOUND, 5, -1, "PO-1001", "reason");

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("reorderThreshold");
    }

    @Test
    @DisplayName("referenceId longer than 100 characters is rejected")
    void oversizedReferenceId_isRejected() {
        StockMovementRequest request = new StockMovementRequest(
                1L, 2L, MovementType.INBOUND, 5, 10, "R".repeat(101), "reason");

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("referenceId");
    }

    @Test
    @DisplayName("reason longer than 255 characters is rejected")
    void oversizedReason_isRejected() {
        StockMovementRequest request = new StockMovementRequest(
                1L, 2L, MovementType.INBOUND, 5, 10, "PO-1001", "R".repeat(256));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("reason");
    }

    // ------------------------------------------------------------------
    // @AssertTrue sign rules
    // ------------------------------------------------------------------

    @Test
    @DisplayName("INBOUND with quantity 0 is rejected")
    void inboundWithZeroQuantity_isRejected() {
        assertThat(violationsOf(withMovement(MovementType.INBOUND, 0)))
                .extracting(ConstraintViolation::getMessage)
                .contains(QUANTITY_RULE_MESSAGE);
    }

    @Test
    @DisplayName("INBOUND with a negative quantity is rejected")
    void inboundWithNegativeQuantity_isRejected() {
        assertThat(violationsOf(withMovement(MovementType.INBOUND, -5)))
                .extracting(ConstraintViolation::getMessage)
                .contains(QUANTITY_RULE_MESSAGE);
    }

    @Test
    @DisplayName("OUTBOUND with quantity 0 is rejected")
    void outboundWithZeroQuantity_isRejected() {
        assertThat(violationsOf(withMovement(MovementType.OUTBOUND, 0)))
                .extracting(ConstraintViolation::getMessage)
                .contains(QUANTITY_RULE_MESSAGE);
    }

    @Test
    @DisplayName("OUTBOUND with a negative quantity is rejected")
    void outboundWithNegativeQuantity_isRejected() {
        assertThat(violationsOf(withMovement(MovementType.OUTBOUND, -5)))
                .extracting(ConstraintViolation::getMessage)
                .contains(QUANTITY_RULE_MESSAGE);
    }

    @Test
    @DisplayName("ADJUSTMENT with quantity 0 is rejected")
    void adjustmentWithZeroQuantity_isRejected() {
        assertThat(violationsOf(withMovement(MovementType.ADJUSTMENT, 0)))
                .extracting(ConstraintViolation::getMessage)
                .contains(QUANTITY_RULE_MESSAGE);
    }

    @Test
    @DisplayName("ADJUSTMENT with a negative quantity is allowed")
    void adjustmentWithNegativeQuantity_isAllowed() {
        assertThat(violationsOf(withMovement(MovementType.ADJUSTMENT, -5))).isEmpty();
    }

    @Test
    @DisplayName("ADJUSTMENT with a positive quantity is allowed")
    void adjustmentWithPositiveQuantity_isAllowed() {
        assertThat(violationsOf(withMovement(MovementType.ADJUSTMENT, 5))).isEmpty();
    }
}
