package com.synapse.scheduling.controller;

import com.synapse.scheduling.dto.request.RoomRequest;
import com.synapse.scheduling.dto.response.ApiResponse;
import com.synapse.scheduling.dto.response.RoomResponse;
import com.synapse.scheduling.service.RoomService;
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
@RequestMapping("/api/v1/scheduling/rooms")
@RequiredArgsConstructor
@Tag(name = "Rooms")
@SecurityRequirement(name = "bearerAuth")
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "List/search rooms")
    public ResponseEntity<ApiResponse<List<RoomResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(roomService.listRooms()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create room (Admin)")
    public ResponseEntity<ApiResponse<RoomResponse>> create(@Valid @RequestBody RoomRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Room created", roomService.createRoom(req)));
    }

    @GetMapping("/{roomId}")
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "Get room by ID")
    public ResponseEntity<ApiResponse<RoomResponse>> get(@PathVariable Long roomId) {
        return ResponseEntity.ok(ApiResponse.success(roomService.getRoom(roomId)));
    }

    @PutMapping("/{roomId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update room (Admin)")
    public ResponseEntity<ApiResponse<RoomResponse>> update(@PathVariable Long roomId,
                                                            @RequestBody RoomRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Room updated", roomService.updateRoom(roomId, req)));
    }
}
