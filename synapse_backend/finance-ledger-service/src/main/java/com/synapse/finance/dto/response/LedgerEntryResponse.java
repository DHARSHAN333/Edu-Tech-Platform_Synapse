package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class LedgerEntryResponse {
    private Long id;
    private String studentId;
    private Long invoiceId;
    private String action;
    private BigDecimal amount;
    private String entryType;
    private BigDecimal balanceAfter;
    private LocalDateTime createdAt;
}
