package com.synapse.finance.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ScholarshipResponse {
    private Long id;
    private String studentId;
    private String termId;
    private String type;
    private BigDecimal amount;
    private String description;
    private String status;
}
