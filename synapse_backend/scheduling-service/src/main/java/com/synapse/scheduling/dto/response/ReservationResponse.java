package com.synapse.scheduling.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ReservationResponse {
    private Long id;
    private String resourceType;
    private Long roomId;
    private Long resourceId;
    private String requestedBy;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String purpose;
}
