package com.synapse.finance.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class InvoiceLineItemRequest {

    private String description;

    @NotNull(message = "Line item amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Line item amount must be positive")
    private BigDecimal amount;
}
