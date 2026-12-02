package com.synapse.scheduling.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ResourceResponse {
    private Long id;
    private String name;
    private String type;
    private Integer quantity;
    private String status;
}
