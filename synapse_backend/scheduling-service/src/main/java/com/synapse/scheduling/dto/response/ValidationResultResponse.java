package com.synapse.scheduling.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ValidationResultResponse {
    private boolean valid;
    private List<String> conflicts;
}
