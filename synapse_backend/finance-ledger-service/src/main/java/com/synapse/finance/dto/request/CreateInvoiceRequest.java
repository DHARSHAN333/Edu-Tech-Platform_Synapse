package com.synapse.finance.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class CreateInvoiceRequest {

    @NotBlank(message = "studentId is required")
    private String studentId;

    @NotBlank(message = "termId is required")
    private String termId;

    private String currency;

    private LocalDate dueDate;

    @Valid
    @NotEmpty(message = "At least one line item is required")
    private List<InvoiceLineItemRequest> lineItems;
}
