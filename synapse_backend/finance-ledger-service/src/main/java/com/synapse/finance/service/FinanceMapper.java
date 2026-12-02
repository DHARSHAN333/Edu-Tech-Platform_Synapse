package com.synapse.finance.service;

import com.synapse.finance.dto.response.*;
import com.synapse.finance.entity.*;

import java.util.stream.Collectors;

public final class FinanceMapper {

    private FinanceMapper() {
    }

    public static InvoiceResponse toInvoiceResponse(Invoice invoice) {
        return InvoiceResponse.builder()
                .id(invoice.getId())
                .studentId(invoice.getStudentId())
                .termId(invoice.getTermId())
                .status(invoice.getStatus())
                .totalAmount(invoice.getTotalAmount())
                .amountPaid(invoice.getAmountPaid())
                .currency(invoice.getCurrency())
                .dueDate(invoice.getDueDate())
                .issuedAt(invoice.getIssuedAt())
                .lineItems(invoice.getLineItems() == null ? null : invoice.getLineItems().stream()
                        .map(FinanceMapper::toLineItemResponse)
                        .collect(Collectors.toList()))
                .build();
    }

    public static InvoiceLineItemResponse toLineItemResponse(InvoiceLineItem item) {
        return InvoiceLineItemResponse.builder()
                .id(item.getId())
                .description(item.getDescription())
                .amount(item.getAmount())
                .build();
    }

    public static PaymentResponse toPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .invoiceId(payment.getInvoice() != null ? payment.getInvoice().getId() : null)
                .studentId(payment.getStudentId())
                .amount(payment.getAmount())
                .method(payment.getMethod())
                .externalReference(payment.getExternalReference())
                .status(payment.getStatus())
                .paidAt(payment.getPaidAt())
                .build();
    }

    public static RefundResponse toRefundResponse(Refund refund) {
        return RefundResponse.builder()
                .id(refund.getId())
                .paymentId(refund.getPaymentId())
                .invoiceId(refund.getInvoiceId())
                .amount(refund.getAmount())
                .reason(refund.getReason())
                .status(refund.getStatus())
                .build();
    }

    public static LedgerEntryResponse toLedgerEntryResponse(LedgerEntry entry) {
        return LedgerEntryResponse.builder()
                .id(entry.getId())
                .studentId(entry.getStudentId())
                .invoiceId(entry.getInvoiceId())
                .action(entry.getAction())
                .amount(entry.getAmount())
                .entryType(entry.getEntryType())
                .balanceAfter(entry.getBalanceAfter())
                .createdAt(entry.getCreatedAt())
                .build();
    }

    public static ScholarshipResponse toScholarshipResponse(Scholarship s) {
        return ScholarshipResponse.builder()
                .id(s.getId())
                .studentId(s.getStudentId())
                .termId(s.getTermId())
                .type(s.getType())
                .amount(s.getAmount())
                .description(s.getDescription())
                .status(s.getStatus())
                .build();
    }
}
