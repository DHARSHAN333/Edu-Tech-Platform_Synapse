package com.synapse.scheduling.dto.request;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CalendarUpdateRequest {

    @Valid
    private List<CalendarEventRequest> events = new ArrayList<>();
}
