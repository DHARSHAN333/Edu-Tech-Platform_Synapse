package com.synapse.scheduling.controller;

import com.synapse.scheduling.dto.request.ReservationRequest;
import com.synapse.scheduling.dto.response.ApiResponse;
import com.synapse.scheduling.dto.response.ReservationResponse;
import com.synapse.scheduling.service.ReservationService;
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
@RequestMapping("/api/v1/scheduling/reservations")
@RequiredArgsConstructor
@Tag(name = "Reservations")
@SecurityRequirement(name = "bearerAuth")
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "List reservations (filters: status/requestedBy)")
    public ResponseEntity<ApiResponse<List<ReservationResponse>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String requestedBy) {
        return ResponseEntity.ok(ApiResponse.success(
                reservationService.listReservations(status, requestedBy)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "Create reservation request")
    public ResponseEntity<ApiResponse<ReservationResponse>> create(
            @Valid @RequestBody ReservationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Reservation requested",
                        reservationService.createReservation(req, currentUser())));
    }

    @PostMapping("/{reservationId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Approve reservation (Admin)")
    public ResponseEntity<ApiResponse<ReservationResponse>> approve(@PathVariable Long reservationId) {
        return ResponseEntity.ok(ApiResponse.success("Reservation approved",
                reservationService.approve(reservationId, currentUser())));
    }

    @PostMapping("/{reservationId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reject reservation (Admin)")
    public ResponseEntity<ApiResponse<ReservationResponse>> reject(@PathVariable Long reservationId) {
        return ResponseEntity.ok(ApiResponse.success("Reservation rejected",
                reservationService.reject(reservationId, currentUser())));
    }

    @DeleteMapping("/{reservationId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cancel reservation (Admin)")
    public ResponseEntity<ApiResponse<Void>> cancel(@PathVariable Long reservationId) {
        reservationService.cancel(reservationId, currentUser());
        return ResponseEntity.ok(ApiResponse.success("Reservation cancelled", null));
    }

    private String currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? String.valueOf(auth.getPrincipal()) : "system";
    }
}
