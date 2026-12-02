package com.synapse.exam.dto.request;

import lombok.Data;

@Data
public class QuestionOptionRequest {
    private String optionLabel;
    private String optionText;
    private boolean correct;
}
