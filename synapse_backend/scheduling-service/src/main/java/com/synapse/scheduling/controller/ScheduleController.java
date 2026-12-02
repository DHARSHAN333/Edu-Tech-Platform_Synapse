package com.synapse.scheduling.controller;

import com.synapse.scheduling.dto.request.ScheduleRequest;
import com.synapse.scheduling.dto.response.ApiResponse;
import com.synapse.scheduling.dto.response.ScheduleResponse;
import com.synapse.scheduling.dto.response.ValidationResultResponse;
import com.synapse.scheduling.service.ScheduleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/scheduling/schedules")
@RequiredArgsConstructor
@Tag(name = "Schedules")
@SecurityRequirement(name = "bearerAuth")
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "List schedules (filters: term/course/instructor/room)")
    public ResponseEntity<ApiResponse<List<ScheduleResponse>>> list(
            @RequestParam(required = false) String termId,
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) String instructorId,
            @RequestParam(required = false) Long roomId) {
        return ResponseEntity.ok(ApiResponse.success(
                scheduleService.listSchedules(termId, courseId, instructorId, roomId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create schedule with recurrence (Admin)")
    public ResponseEntity<ApiResponse<ScheduleResponse>> create(@Valid @RequestBody ScheduleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Schedule created",
                        scheduleService.createSchedule(req, currentUser())));
    }

    @GetMapping("/{scheduleId}")
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "Get schedule by ID")
    public ResponseEntity<ApiResponse<ScheduleResponse>> get(@PathVariable Long scheduleId) {
        return ResponseEntity.ok(ApiResponse.success(scheduleService.getSchedule(scheduleId)));
    }

    @PutMapping("/{scheduleId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update schedule (Admin)")
    public ResponseEntity<ApiResponse<ScheduleResponse>> update(@PathVariable Long scheduleId,
                                                                @RequestBody ScheduleRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Schedule updated",
                scheduleService.updateSchedule(scheduleId, req, currentUser())));
    }

    @PostMapping("/{scheduleId}/validate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Validate schedule conflicts (room/instructor/time) (Admin)")
    public ResponseEntity<ApiResponse<ValidationResultResponse>> validate(@PathVariable Long scheduleId) {
        return ResponseEntity.ok(ApiResponse.success("Validation complete",
                scheduleService.validateSchedule(scheduleId)));
    }

    private String currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? String.valueOf(auth.getPrincipal()) : "system";
    }
}
