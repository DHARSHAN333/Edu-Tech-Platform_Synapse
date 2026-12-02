package com.synapse.scheduling.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CalendarEventRequest {

    @NotBlank(message = "eventName is required")
    private String eventName;

    private LocalDate eventDate;
    private String eventType;
    private String description;
}
