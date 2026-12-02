package com.synapse.exam.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssignInstructorRequest {

    @NotBlank
    private String instructorId;
}
