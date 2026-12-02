package com.synapse.assignment.dto.request;

import com.synapse.assignment.enums.AnswerOption;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnswerRequest {

    @NotNull(message = "Question ID is required")
    private UUID questionId;

    private AnswerOption selectedOption;
}
