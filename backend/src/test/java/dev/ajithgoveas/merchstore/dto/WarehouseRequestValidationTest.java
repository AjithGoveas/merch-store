package dev.ajithgoveas.merchstore.dto;

import dev.ajithgoveas.merchstore.dto.request.WarehouseRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("WarehouseRequest bean validation")
class WarehouseRequestValidationTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    private static WarehouseRequest validRequest() {
        return new WarehouseRequest("WH-EAST", "East Warehouse", "New York", true);
    }

    private static Set<ConstraintViolation<WarehouseRequest>> violationsOf(WarehouseRequest request) {
        return VALIDATOR.validate(request);
    }

    @Test
    @DisplayName("a fully populated request has no violations")
    void validRequest_hasNoViolations() {
        assertThat(violationsOf(validRequest())).isEmpty();
    }

    @Test
    @DisplayName("a null active flag is allowed")
    void nullActive_isAllowed() {
        WarehouseRequest request = new WarehouseRequest("WH-EAST", "East Warehouse", "New York", null);

        assertThat(violationsOf(request)).isEmpty();
    }

    @Test
    @DisplayName("blank code is rejected")
    void blankCode_isRejected() {
        WarehouseRequest request = new WarehouseRequest("   ", "East Warehouse", "New York", true);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("code");
    }

    @Test
    @DisplayName("null code is rejected")
    void nullCode_isRejected() {
        WarehouseRequest request = new WarehouseRequest(null, "East Warehouse", "New York", true);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("code");
    }

    @Test
    @DisplayName("code longer than 32 characters is rejected")
    void oversizedCode_isRejected() {
        WarehouseRequest request = new WarehouseRequest("W".repeat(33), "East Warehouse", "New York", true);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("code");
    }

    @Test
    @DisplayName("blank name is rejected")
    void blankName_isRejected() {
        WarehouseRequest request = new WarehouseRequest("WH-EAST", "   ", "New York", true);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }

    @Test
    @DisplayName("null name is rejected")
    void nullName_isRejected() {
        WarehouseRequest request = new WarehouseRequest("WH-EAST", null, "New York", true);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }

    @Test
    @DisplayName("blank location is rejected")
    void blankLocation_isRejected() {
        WarehouseRequest request = new WarehouseRequest("WH-EAST", "East Warehouse", "   ", true);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("location");
    }

    @Test
    @DisplayName("null location is rejected")
    void nullLocation_isRejected() {
        WarehouseRequest request = new WarehouseRequest("WH-EAST", "East Warehouse", null, true);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("location");
    }
}
