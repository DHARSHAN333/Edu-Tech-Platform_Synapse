package com.synapse.scheduling.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class CalendarEventResponse {
    private Long id;
    private Long termId;
    private String eventName;
    private LocalDate eventDate;
    private String eventType;
    private String description;
}
