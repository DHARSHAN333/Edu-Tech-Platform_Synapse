package com.synapse.scheduling.controller;

import com.synapse.scheduling.dto.request.CalendarUpdateRequest;
import com.synapse.scheduling.dto.request.TermRequest;
import com.synapse.scheduling.dto.response.ApiResponse;
import com.synapse.scheduling.dto.response.CalendarEventResponse;
import com.synapse.scheduling.dto.response.TermResponse;
import com.synapse.scheduling.service.TermService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/scheduling/terms")
@RequiredArgsConstructor
@Tag(name = "Terms & Calendar")
@SecurityRequirement(name = "bearerAuth")
public class TermController {

    private final TermService termService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR','SERVICE')")
    @Operation(summary = "List terms")
    public ResponseEntity<ApiResponse<List<TermResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(termService.listTerms()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create term (Admin)")
    public ResponseEntity<ApiResponse<TermResponse>> create(@Valid @RequestBody TermRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Term created", termService.createTerm(req)));
    }

    @GetMapping("/{termId}")
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "Get term by ID")
    public ResponseEntity<ApiResponse<TermResponse>> get(@PathVariable Long termId) {
        return ResponseEntity.ok(ApiResponse.success(termService.getTerm(termId)));
    }

    @PutMapping("/{termId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update term dates/status (Admin)")
    public ResponseEntity<ApiResponse<TermResponse>> update(@PathVariable Long termId,
                                                            @RequestBody TermRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Term updated", termService.updateTerm(termId, req)));
    }

    @DeleteMapping("/{termId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete term (Admin)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long termId) {
        termService.deleteTerm(termId);
        return ResponseEntity.ok(ApiResponse.success("Term deleted", null));
    }

    @GetMapping("/{termId}/calendar")
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "Get term calendar events")
    public ResponseEntity<ApiResponse<List<CalendarEventResponse>>> getCalendar(@PathVariable Long termId) {
        return ResponseEntity.ok(ApiResponse.success(termService.getCalendar(termId)));
    }

    @PutMapping("/{termId}/calendar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update term calendar events/holidays (Admin)")
    public ResponseEntity<ApiResponse<List<CalendarEventResponse>>> updateCalendar(
            @PathVariable Long termId,
            @Valid @RequestBody CalendarUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Calendar updated",
                termService.updateCalendar(termId, req)));
    }
}
