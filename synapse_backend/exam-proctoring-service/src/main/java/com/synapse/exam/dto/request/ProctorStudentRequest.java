package com.synapse.exam.dto.request;

import lombok.Data;

@Data
public class ProctorStudentRequest {
    private String studentId;
    private Long attemptId;
    private boolean flagged;
    private String note;
}
