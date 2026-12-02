package com.synapse.exam.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ResultResponse {

    private Long id;
    private Long examId;
    private String examTitle;
    private Integer totalMarks;
    private String studentId;
    private Long attemptId;
    private Double score;
    private String grade;
    private boolean published;
    private boolean finalized;
}
