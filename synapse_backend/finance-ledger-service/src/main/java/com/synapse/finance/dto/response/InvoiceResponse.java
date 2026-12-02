package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class InvoiceResponse {
    private Long id;
    private String studentId;
    private String termId;
    private String status;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private String currency;
    private LocalDate dueDate;
    private LocalDateTime issuedAt;
    private List<InvoiceLineItemResponse> lineItems;
}
