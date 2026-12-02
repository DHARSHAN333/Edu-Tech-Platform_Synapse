package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private Long invoiceId;
    private String studentId;
    private BigDecimal amount;
    private String method;
    private String externalReference;
    private String status;
    private LocalDateTime paidAt;
}
