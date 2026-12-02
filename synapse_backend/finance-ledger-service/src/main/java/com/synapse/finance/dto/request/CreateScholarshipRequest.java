package com.synapse.finance.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateScholarshipRequest {

    @NotBlank(message = "studentId is required")
    private String studentId;

    private String termId;

    private String type;

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Scholarship amount must be positive")
    private BigDecimal amount;

    private String description;
}
