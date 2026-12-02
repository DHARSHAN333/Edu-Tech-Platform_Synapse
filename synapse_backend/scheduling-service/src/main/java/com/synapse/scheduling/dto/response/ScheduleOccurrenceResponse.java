package com.synapse.scheduling.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
public class ScheduleOccurrenceResponse {
    private Long id;
    private Long scheduleId;
    private LocalDate occurrenceDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Long roomId;
}
