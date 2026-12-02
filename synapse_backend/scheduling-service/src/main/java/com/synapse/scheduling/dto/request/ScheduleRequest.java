package com.synapse.scheduling.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ScheduleRequest {

    private String termId;
    private String courseId;
    private String instructorId;

    @NotNull(message = "roomId is required")
    private Long roomId;

    private String title;
    private String dayOfWeek;

    @NotNull(message = "startTime is required")
    private LocalTime startTime;

    @NotNull(message = "endTime is required")
    private LocalTime endTime;

    private String recurrenceRule;
    private LocalDate startDate;
    private LocalDate endDate;
}
