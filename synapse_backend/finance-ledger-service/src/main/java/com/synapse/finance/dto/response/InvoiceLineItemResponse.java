package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class InvoiceLineItemResponse {
    private Long id;
    private String description;
    private BigDecimal amount;
}
