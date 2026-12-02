package com.synapse.finance.controller;

import com.synapse.finance.dto.request.CreateScholarshipRequest;
import com.synapse.finance.dto.response.ApiResponse;
import com.synapse.finance.dto.response.ScholarshipResponse;
import com.synapse.finance.service.FinanceService;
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
@RequestMapping("/api/v1/finance/scholarships")
@RequiredArgsConstructor
@Tag(name = "Scholarships")
@SecurityRequirement(name = "bearerAuth")
public class ScholarshipController {

    private final FinanceService financeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Apply a scholarship/waiver (Admin)")
    public ResponseEntity<ApiResponse<ScholarshipResponse>> apply(
            @Valid @RequestBody CreateScholarshipRequest req) {
        ScholarshipResponse created = financeService.applyScholarship(req, SecurityUtils.currentPrincipalId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Scholarship applied", created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "List scholarships (Admin)")
    public ResponseEntity<ApiResponse<List<ScholarshipResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(financeService.listScholarships()));
    }
}
