package com.synapse.exam.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class QuestionResponse {

    private Long id;
    private String questionText;
    private Integer marks;
    private Integer sequenceNumber;
    private String questionType;
    private List<OptionResponse> options;

    @Data
    @Builder
    public static class OptionResponse {
        private Long id;
        private String optionLabel;
        private String optionText;
        // null for students so the answer key is never leaked
        private Boolean correct;
    }
}
