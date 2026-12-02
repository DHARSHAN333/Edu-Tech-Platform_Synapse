package com.synapse.scheduling.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ResourceRequest {

    @NotBlank(message = "name is required")
    private String name;

    private String type;
    private Integer quantity;
    private String status;
}
