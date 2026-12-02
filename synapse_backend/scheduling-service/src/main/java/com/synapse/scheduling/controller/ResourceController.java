package com.synapse.scheduling.controller;

import com.synapse.scheduling.dto.request.ResourceRequest;
import com.synapse.scheduling.dto.response.ApiResponse;
import com.synapse.scheduling.dto.response.ResourceResponse;
import com.synapse.scheduling.service.ResourceService;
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
@RequestMapping("/api/v1/scheduling/resources")
@RequiredArgsConstructor
@Tag(name = "Resources")
@SecurityRequirement(name = "bearerAuth")
public class ResourceController {

    private final ResourceService resourceService;

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','COORDINATOR','ADMIN','FINANCE_OFFICER','EXAM_COORDINATOR')")
    @Operation(summary = "List resources")
    public ResponseEntity<ApiResponse<List<ResourceResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(resourceService.listResources()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create resource (Admin)")
    public ResponseEntity<ApiResponse<ResourceResponse>> create(@Valid @RequestBody ResourceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Resource created", resourceService.createResource(req)));
    }

    @PutMapping("/{resourceId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update resource status (Admin)")
    public ResponseEntity<ApiResponse<ResourceResponse>> update(@PathVariable Long resourceId,
                                                                @RequestBody ResourceRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Resource updated",
                resourceService.updateResource(resourceId, req)));
    }
}
