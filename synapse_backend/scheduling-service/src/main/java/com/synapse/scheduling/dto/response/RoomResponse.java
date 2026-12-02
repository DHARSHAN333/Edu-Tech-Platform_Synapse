package com.synapse.scheduling.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RoomResponse {
    private Long id;
    private String name;
    private String code;
    private Integer capacity;
    private String building;
    private String resourcesAvailable;
    private String status;
}
