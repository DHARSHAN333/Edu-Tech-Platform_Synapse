package com.synapse.scheduling.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoomRequest {

    @NotBlank(message = "name is required")
    private String name;

    private String code;
    private Integer capacity;
    private String building;
    private String resourcesAvailable;
    private String status;
}
