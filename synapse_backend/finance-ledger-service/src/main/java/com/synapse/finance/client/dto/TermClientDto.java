package com.synapse.finance.client.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class TermClientDto {
    private Long id;
    private String name;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private Double amount;
}
