package com.synapse.finance.controller;

import com.synapse.finance.dto.request.RecordPaymentRequest;
import com.synapse.finance.dto.response.ApiResponse;
import com.synapse.finance.dto.response.PaymentResponse;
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
@RequestMapping("/api/v1/finance/payments")
@RequiredArgsConstructor
@Tag(name = "Payments")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final FinanceService financeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Record a payment (Admin)")
    public ResponseEntity<ApiResponse<PaymentResponse>> record(
            @Valid @RequestBody RecordPaymentRequest req) {
        PaymentResponse created = financeService.recordPayment(req, SecurityUtils.currentPrincipalId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment recorded", created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "List payments (Admin)")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> list(
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) Long invoiceId,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(ApiResponse.success(
                financeService.listPayments(studentId, invoiceId, status)));
    }

    @GetMapping("/{paymentId}")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Get payment by id (Admin)")
    public ResponseEntity<ApiResponse<PaymentResponse>> get(@PathVariable Long paymentId) {
        return ResponseEntity.ok(ApiResponse.success(financeService.getPayment(paymentId)));
    }
}
