package com.synapse.finance.dto.request;

import lombok.Data;

@Data
public class InvoiceImportRow {
    private Integer row;   // sheet row number, for error reporting
    private String course; // course name or code
    private String term;   // term name
    private Double amount;
}
