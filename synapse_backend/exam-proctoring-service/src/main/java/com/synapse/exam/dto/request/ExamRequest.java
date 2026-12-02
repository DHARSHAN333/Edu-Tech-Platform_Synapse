package com.synapse.exam.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ExamRequest {

    @NotBlank
    private String title;

    private String description;
    private String courseId;
    private Integer totalMarks;
    private Integer passingMarks;
    private Integer durationMinutes;
    private Integer allowedAttempts;
    private boolean randomizeQuestions;
}
