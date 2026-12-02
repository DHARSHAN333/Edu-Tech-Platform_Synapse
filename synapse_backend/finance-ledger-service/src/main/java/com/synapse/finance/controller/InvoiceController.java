package com.synapse.finance.controller;

import com.synapse.finance.dto.request.CreateInvoiceRequest;
import com.synapse.finance.dto.request.InvoiceImportRow;
import com.synapse.finance.dto.response.ApiResponse;
import com.synapse.finance.dto.response.BulkInvoiceResult;
import com.synapse.finance.dto.response.InvoiceResponse;
import com.synapse.finance.exception.CustomException;
import com.synapse.finance.service.FinanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/v1/finance/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices")
@SecurityRequirement(name = "bearerAuth")
public class InvoiceController {

    private final FinanceService financeService;

    @GetMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "List/search invoices (Admin)")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> list(
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String term,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(ApiResponse.success(
                financeService.listInvoices(studentId, term, status)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Create and issue invoice (Admin)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> create(
            @Valid @RequestBody CreateInvoiceRequest req) {
        InvoiceResponse created = financeService.createInvoice(req, SecurityUtils.currentPrincipalId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Invoice created", created));
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Import invoices from (Course, Term, Amount) rows — students/terms resolved server-side")
    public ResponseEntity<ApiResponse<BulkInvoiceResult>> importInvoices(
            @RequestBody List<InvoiceImportRow> rows) {
        if (rows == null || rows.isEmpty()) {
            throw CustomException.badRequest("No invoices to import");
        }
        String actor = SecurityUtils.currentPrincipalId();
        // Resolve courses/terms/enrollments from the owning services, then create per-student invoices.
        FinanceService.ImportPlan plan = financeService.resolveImport(rows);
        int created = 0;
        List<BulkInvoiceResult.RowError> errors = new ArrayList<>(plan.errors);
        for (int i = 0; i < plan.payloads.size(); i++) {
            try {
                // each call goes through the transactional proxy → per-row commit/rollback
                financeService.createInvoice(plan.payloads.get(i), actor);
                created++;
            } catch (Exception e) {
                errors.add(BulkInvoiceResult.RowError.builder()
                        .row(plan.sourceRows.get(i))
                        .reason(e.getMessage())
                        .build());
            }
        }
        errors.sort((a, b) -> Integer.compare(a.getRow(), b.getRow()));
        BulkInvoiceResult result = BulkInvoiceResult.builder()
                .created(created)
                .failed(errors.size())
                .errors(errors)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Imported " + created + " invoice(s)", result));
    }

    @GetMapping("/template")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Download the invoice import template (courses + active term, from the database)")
    public ResponseEntity<byte[]> downloadTemplate() {
        byte[] body = financeService.buildInvoiceTemplate();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"invoice-import-data.xlsx\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }

    @GetMapping("/{invoiceId}")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Get invoice by id (Admin)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> get(@PathVariable Long invoiceId) {
        return ResponseEntity.ok(ApiResponse.success(financeService.getInvoice(invoiceId)));
    }

    @PostMapping("/{invoiceId}/void")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    @Operation(summary = "Void invoice (Admin)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> voidInvoice(@PathVariable Long invoiceId) {
        InvoiceResponse voided = financeService.voidInvoice(invoiceId, SecurityUtils.currentPrincipalId());
        return ResponseEntity.ok(ApiResponse.success("Invoice voided", voided));
    }
}
