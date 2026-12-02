package com.synapse.exam.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class QuestionRequest {

    @NotBlank
    private String questionText;

    private Integer marks;
    private Integer sequenceNumber;
    private String questionType;
    private List<QuestionOptionRequest> options;
}
