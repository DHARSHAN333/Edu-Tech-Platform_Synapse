package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BalanceResponse {
    private String studentId;
    private BigDecimal outstandingBalance;
    private BigDecimal totalInvoiced;
    private BigDecimal totalPaid;
}
