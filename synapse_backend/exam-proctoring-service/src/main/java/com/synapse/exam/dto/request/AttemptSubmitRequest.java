package com.synapse.exam.dto.request;

import lombok.Data;

import java.util.List;

@Data
public class AttemptSubmitRequest {
    private List<AnswerSubmission> answers;

    @Data
    public static class AnswerSubmission {
        private Long questionId;
        private Long selectedOptionId;
    }
}
