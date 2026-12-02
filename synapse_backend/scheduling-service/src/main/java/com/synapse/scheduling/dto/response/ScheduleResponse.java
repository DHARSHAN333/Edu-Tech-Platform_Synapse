package com.synapse.scheduling.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
public class ScheduleResponse {
    private Long id;
    private String termId;
    private String courseId;
    private String instructorId;
    private Long roomId;
    private String title;
    private String dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private String recurrenceRule;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<ScheduleOccurrenceResponse> occurrences;
}
