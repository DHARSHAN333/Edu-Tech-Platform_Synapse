package com.synapse.exam.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealRequest {

    @NotNull
    private Long examId;

    private Long resultId;
    private String studentId;
    private String reason;
}
