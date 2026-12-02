package com.synapse.finance.client.dto;

import lombok.Data;

@Data
public class EnrollmentClientDto {
    private String userId;
    private String courseId;
    private String status;
    private String userRole;
}
