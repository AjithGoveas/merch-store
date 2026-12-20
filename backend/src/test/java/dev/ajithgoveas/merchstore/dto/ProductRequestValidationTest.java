package dev.ajithgoveas.merchstore.dto;

import dev.ajithgoveas.merchstore.dto.request.ProductRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ProductRequest bean validation")
class ProductRequestValidationTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    private static ProductRequest validRequest() {
        return new ProductRequest(
                "SKU-001",
                "Classic Tee",
                "100% cotton",
                "apparel",
                new BigDecimal("19.99")
        );
    }

    private static Set<ConstraintViolation<ProductRequest>> violationsOf(ProductRequest request) {
        return VALIDATOR.validate(request);
    }

    @Test
    @DisplayName("a fully populated request has no violations")
    void validRequest_hasNoViolations() {
        assertThat(violationsOf(validRequest())).isEmpty();
    }

    @Test
    @DisplayName("blank SKU is rejected")
    void blankSku_isRejected() {
        ProductRequest request = new ProductRequest("   ", "Classic Tee", null, null, new BigDecimal("19.99"));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("sku");
    }

    @Test
    @DisplayName("null SKU is rejected")
    void nullSku_isRejected() {
        ProductRequest request = new ProductRequest(null, "Classic Tee", null, null, new BigDecimal("19.99"));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("sku");
    }

    @Test
    @DisplayName("SKU longer than 64 characters is rejected")
    void oversizedSku_isRejected() {
        ProductRequest request = new ProductRequest("S".repeat(65), "Classic Tee", null, null, new BigDecimal("19.99"));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("sku");
    }

    @Test
    @DisplayName("blank name is rejected")
    void blankName_isRejected() {
        ProductRequest request = new ProductRequest("SKU-001", "   ", null, null, new BigDecimal("19.99"));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }

    @Test
    @DisplayName("null name is rejected")
    void nullName_isRejected() {
        ProductRequest request = new ProductRequest("SKU-001", null, null, null, new BigDecimal("19.99"));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }

    @Test
    @DisplayName("null unit price is rejected")
    void nullUnitPrice_isRejected() {
        ProductRequest request = new ProductRequest("SKU-001", "Classic Tee", null, null, null);

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("unitPrice");
    }

    @Test
    @DisplayName("zero unit price is rejected")
    void zeroUnitPrice_isRejected() {
        ProductRequest request = new ProductRequest("SKU-001", "Classic Tee", null, null, new BigDecimal("0.0"));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("unitPrice");
    }

    @Test
    @DisplayName("negative unit price is rejected")
    void negativeUnitPrice_isRejected() {
        ProductRequest request = new ProductRequest("SKU-001", "Classic Tee", null, null, new BigDecimal("-0.01"));

        assertThat(violationsOf(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("unitPrice");
    }
}
