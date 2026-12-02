package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class BulkInvoiceResult {

    private int created;
    private int failed;
    private List<RowError> errors;

    @Data
    @Builder
    public static class RowError {
        private int row;       // 1-based row number (data rows, excluding header)
        private String reason;
    }
}
