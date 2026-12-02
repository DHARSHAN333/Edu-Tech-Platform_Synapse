package com.synapse.exam.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProctorSessionRequest {

    @NotNull
    private Long examId;

    private String proctorId;
    private Long windowId;
}
