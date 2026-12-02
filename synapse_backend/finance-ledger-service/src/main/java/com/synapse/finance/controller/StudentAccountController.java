package com.synapse.finance.controller;

import com.synapse.finance.dto.response.ApiResponse;
import com.synapse.finance.dto.response.BalanceResponse;
import com.synapse.finance.dto.response.InvoiceResponse;
import com.synapse.finance.dto.response.LedgerEntryResponse;
import com.synapse.finance.exception.CustomException;
import com.synapse.finance.service.FinanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/finance/students")
@RequiredArgsConstructor
@Tag(name = "Student Accounts")
@SecurityRequirement(name = "bearerAuth")
public class StudentAccountController {

    private final FinanceService financeService;

    @GetMapping("/{studentId}/ledger")
    @PreAuthorize("hasAnyRole('STUDENT','FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Get student ledger statement (Student owner / Admin)")
    public ResponseEntity<ApiResponse<List<LedgerEntryResponse>>> getLedger(@PathVariable String studentId) {
        enforceOwnership(studentId);
        return ResponseEntity.ok(ApiResponse.success(financeService.getStudentLedger(studentId)));
    }

    @GetMapping("/{studentId}/balance")
    @PreAuthorize("hasAnyRole('STUDENT','FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Get current outstanding balance (Student owner / Admin)")
    public ResponseEntity<ApiResponse<BalanceResponse>> getBalance(@PathVariable String studentId) {
        enforceOwnership(studentId);
        return ResponseEntity.ok(ApiResponse.success(financeService.getStudentBalance(studentId)));
    }

    @GetMapping("/{studentId}/invoices")
    @PreAuthorize("hasAnyRole('STUDENT','FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "List a student's invoices (Student owner / Admin)")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> getInvoices(@PathVariable String studentId) {
        enforceOwnership(studentId);
        return ResponseEntity.ok(ApiResponse.success(financeService.listInvoices(studentId, null, null)));
    }

    private void enforceOwnership(String studentId) {
        if (SecurityUtils.hasRole("STUDENT") && !SecurityUtils.hasRole("ADMIN")) {
            String principalId = SecurityUtils.currentPrincipalId();
            if (principalId == null || !principalId.equals(studentId)) {
                throw CustomException.forbidden("You may only access your own finance records");
            }
        }
    }
}
