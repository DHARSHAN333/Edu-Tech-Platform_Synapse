package com.synapse.finance.controller;

import com.synapse.finance.dto.request.CreateRefundRequest;
import com.synapse.finance.dto.response.ApiResponse;
import com.synapse.finance.dto.response.RefundResponse;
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
@RequestMapping("/api/v1/finance/refunds")
@RequiredArgsConstructor
@Tag(name = "Refunds")
@SecurityRequirement(name = "bearerAuth")
public class RefundController {

    private final FinanceService financeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Create a refund (Admin)")
    public ResponseEntity<ApiResponse<RefundResponse>> create(
            @Valid @RequestBody CreateRefundRequest req) {
        RefundResponse created = financeService.createRefund(req, SecurityUtils.currentPrincipalId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Refund created", created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "List refunds (Admin)")
    public ResponseEntity<ApiResponse<List<RefundResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(financeService.listRefunds()));
    }
}
