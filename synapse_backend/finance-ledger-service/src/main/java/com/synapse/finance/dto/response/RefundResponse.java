package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RefundResponse {
    private Long id;
    private Long paymentId;
    private Long invoiceId;
    private BigDecimal amount;
    private String reason;
    private String status;
}
