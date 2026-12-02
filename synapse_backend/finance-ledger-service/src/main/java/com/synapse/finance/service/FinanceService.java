package com.synapse.finance.service;

import com.synapse.finance.client.CourseServiceClient;
import com.synapse.finance.client.EnrollmentServiceClient;
import com.synapse.finance.client.NotificationServiceClient;
import com.synapse.finance.client.SchedulingServiceClient;
import com.synapse.finance.client.dto.CourseClientDto;
import com.synapse.finance.client.dto.DispatchNotificationRequest;
import com.synapse.finance.client.dto.EnrollmentClientDto;
import com.synapse.finance.client.dto.TermClientDto;
import com.synapse.finance.dto.request.*;
import com.synapse.finance.dto.response.*;
import com.synapse.finance.entity.*;
import com.synapse.finance.exception.CustomException;
import com.synapse.finance.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinanceService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final StudentAccountBalanceRepository balanceRepository;
    private final NotificationServiceClient notificationServiceClient;
    private final CourseServiceClient courseServiceClient;
    private final SchedulingServiceClient schedulingServiceClient;
    private final EnrollmentServiceClient enrollmentServiceClient;

    private static final String STATUS_ISSUED = "ISSUED";
    private static final String STATUS_PARTIALLY_PAID = "PARTIALLY_PAID";
    private static final String STATUS_PAID = "PAID";
    private static final String STATUS_VOID = "VOID";

    // ── Invoices ────────────────────────────────────────────────────────────

    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest req, String actor) {
        if (req.getLineItems() == null || req.getLineItems().isEmpty()) {
            throw CustomException.badRequest("At least one line item is required");
        }

        BigDecimal total = BigDecimal.ZERO;
        Invoice invoice = new Invoice();
        invoice.setStudentId(req.getStudentId());
        invoice.setTermId(req.getTermId());
        invoice.setCurrency(req.getCurrency() != null && !req.getCurrency().isBlank()
                ? req.getCurrency() : "INR");
        invoice.setDueDate(req.getDueDate());
        invoice.setStatus(STATUS_ISSUED);
        invoice.setAmountPaid(BigDecimal.ZERO);
        invoice.setIssuedAt(LocalDateTime.now());

        List<InvoiceLineItem> items = new ArrayList<>();
        for (InvoiceLineItemRequest li : req.getLineItems()) {
            if (li.getAmount() == null || li.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw CustomException.badRequest("Line item amount must be positive");
            }
            InvoiceLineItem item = new InvoiceLineItem();
            item.setInvoice(invoice);
            item.setDescription(li.getDescription());
            item.setAmount(li.getAmount());
            item.setQuantity(1);
            items.add(item);
            total = total.add(li.getAmount());
        }
        invoice.setTotalAmount(total);
        invoice.setLineItems(items);

        Invoice saved = invoiceRepository.save(invoice);

        StudentAccountBalance balance = upsertBalanceForInvoice(req.getStudentId(), total);

        writeLedgerEntry(req.getStudentId(), saved.getId(), "INVOICE_ISSUED", total,
                "DEBIT", balance.getOutstandingBalance());

        log.info("[FINANCE_EVENT] action=INVOICE_ISSUED invoiceId={} studentId={} actor={}",
                saved.getId(), req.getStudentId(), actor);

        notifyStudentInvoiceIssued(saved, total);

        return FinanceMapper.toInvoiceResponse(saved);
    }

    // ── Invoice import (server-side resolution) ──────────────────────────────
    // Holds the resolved invoice payloads to create plus per-row resolution errors.
    public static class ImportPlan {
        public final List<CreateInvoiceRequest> payloads = new ArrayList<>();
        public final List<Integer> sourceRows = new ArrayList<>();
        public final List<BulkInvoiceResult.RowError> errors = new ArrayList<>();

        void addError(int row, String reason) {
            errors.add(BulkInvoiceResult.RowError.builder().row(row).reason(reason).build());
        }
    }

    /**
     * Resolve imported (Course, Term, Amount) rows into per-student invoice requests by fetching
     * courses, terms and enrollments live from their owning services (no client-supplied lookups).
     */
    @Transactional(readOnly = true)
    public ImportPlan resolveImport(List<InvoiceImportRow> rows) {
        ImportPlan plan = new ImportPlan();
        if (rows == null || rows.isEmpty()) {
            return plan;
        }

        Map<String, CourseClientDto> courseByKey = new HashMap<>();
        try {
            List<CourseClientDto> courses = courseServiceClient.listCourses().getData();
            if (courses != null) {
                for (CourseClientDto c : courses) {
                    if (c.getCourseName() != null) courseByKey.put(c.getCourseName().trim().toLowerCase(), c);
                    if (c.getCourseCode() != null) courseByKey.put(c.getCourseCode().trim().toLowerCase(), c);
                }
            }
        } catch (Exception e) {
            throw CustomException.badRequest("Unable to load courses: " + e.getMessage());
        }

        Map<String, TermClientDto> termByName = new HashMap<>();
        try {
            List<TermClientDto> terms = schedulingServiceClient.listTerms().getData();
            if (terms != null) {
                for (TermClientDto t : terms) {
                    if (t.getName() != null) termByName.put(t.getName().trim().toLowerCase(), t);
                }
            }
        } catch (Exception e) {
            throw CustomException.badRequest("Unable to load terms: " + e.getMessage());
        }

        Map<String, List<String>> enrolledCache = new HashMap<>();
        // Existing (non-void) invoice line-item descriptions per student+term — to skip duplicates.
        Map<String, Set<String>> existingByStudentTerm = new HashMap<>();
        // Guards against duplicates within a single import (e.g. a course listed twice).
        Set<String> batchSeen = new HashSet<>();

        for (int i = 0; i < rows.size(); i++) {
            InvoiceImportRow r = rows.get(i);
            int rowNo = r.getRow() != null ? r.getRow() : i + 1;
            String courseKey = r.getCourse() == null ? "" : r.getCourse().trim().toLowerCase();
            String termKey = r.getTerm() == null ? "" : r.getTerm().trim().toLowerCase();
            Double amount = r.getAmount();

            if (amount == null || amount <= 0) { plan.addError(rowNo, "Invalid or missing amount"); continue; }
            CourseClientDto course = courseByKey.get(courseKey);
            if (course == null) { plan.addError(rowNo, "Unknown course \"" + r.getCourse() + "\""); continue; }
            TermClientDto term = termByName.get(termKey);
            if (term == null) { plan.addError(rowNo, "Unknown term \"" + r.getTerm() + "\""); continue; }
            if (term.getEndDate() == null) { plan.addError(rowNo, "Term \"" + r.getTerm() + "\" has no end date"); continue; }

            List<String> studentIds = enrolledCache.computeIfAbsent(course.getCourseId(), cid -> {
                try {
                    List<EnrollmentClientDto> ens = enrollmentServiceClient
                            .getEnrollmentsByCourse(UUID.fromString(cid)).getData();
                    Set<String> ids = new LinkedHashSet<>();
                    if (ens != null) {
                        for (EnrollmentClientDto en : ens) {
                            // Invoice every enrolled member except instructors (role may be unset
                            // for students enrolled via some paths, so exclude instructors rather
                            // than require an explicit STUDENT role).
                            if (en.getUserId() != null && !"INSTRUCTOR".equalsIgnoreCase(en.getUserRole())) {
                                ids.add(en.getUserId());
                            }
                        }
                    }
                    return new ArrayList<>(ids);
                } catch (Exception e) {
                    return new ArrayList<>();
                }
            });
            if (studentIds.isEmpty()) {
                plan.addError(rowNo, "No students enrolled in \"" + course.getCourseName() + "\"");
                continue;
            }

            String description = course.getCourseName() + " — " + term.getName();
            int skipped = 0;
            for (String sid : studentIds) {
                String key = sid + "|" + term.getName() + "|" + description;
                // Skip if this student already has a (non-void) invoice for this course+term,
                // or it was already queued earlier in this same import.
                if (batchSeen.contains(key) || existingInvoiceDescriptions(existingByStudentTerm, sid, term.getName()).contains(description)) {
                    skipped++;
                    continue;
                }
                CreateInvoiceRequest req = new CreateInvoiceRequest();
                req.setStudentId(sid);
                req.setTermId(term.getName());
                req.setCurrency("INR");
                req.setDueDate(term.getEndDate());
                InvoiceLineItemRequest li = new InvoiceLineItemRequest();
                li.setDescription(description);
                li.setAmount(BigDecimal.valueOf(amount));
                req.setLineItems(List.of(li));
                plan.payloads.add(req);
                plan.sourceRows.add(rowNo);
                batchSeen.add(key);
            }
            if (skipped > 0) {
                plan.addError(rowNo, skipped + " student(s) already invoiced for \""
                        + course.getCourseName() + "\" in " + term.getName() + " — skipped");
            }
        }
        return plan;
    }

    // Line-item descriptions of a student's existing non-void invoices for a term (cached).
    private Set<String> existingInvoiceDescriptions(Map<String, Set<String>> cache, String studentId, String termId) {
        return cache.computeIfAbsent(studentId + "|" + termId, k -> {
            Set<String> descs = new HashSet<>();
            for (Invoice inv : invoiceRepository.findByStudentIdAndTermId(studentId, termId)) {
                if (STATUS_VOID.equals(inv.getStatus())) {
                    continue;
                }
                if (inv.getLineItems() != null) {
                    for (InvoiceLineItem li : inv.getLineItems()) {
                        if (li.getDescription() != null) descs.add(li.getDescription());
                    }
                }
            }
            return descs;
        });
    }

    /** Build a Course/Term/Amount template populated from live courses + the active term. */
    public byte[] buildInvoiceTemplate() {
        List<CourseClientDto> courses;
        List<TermClientDto> terms;
        try { courses = courseServiceClient.listCourses().getData(); } catch (Exception e) { courses = null; }
        try { terms = schedulingServiceClient.listTerms().getData(); } catch (Exception e) { terms = null; }
        courses = courses != null ? new ArrayList<>(courses) : new ArrayList<>();
        terms = terms != null ? terms : new ArrayList<>();

        TermClientDto active = terms.stream()
                .filter(t -> "ACTIVE".equalsIgnoreCase(t.getStatus()))
                .findFirst()
                .orElse(terms.isEmpty() ? null : terms.get(0));
        String termName = active != null && active.getName() != null ? active.getName() : "";
        Double amount = active != null ? active.getAmount() : null;
        courses.sort((a, b) -> String.valueOf(a.getCourseName()).compareToIgnoreCase(String.valueOf(b.getCourseName())));

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Invoices");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Course");
            header.createCell(1).setCellValue("Term");
            header.createCell(2).setCellValue("Amount");
            int rowIdx = 1;
            for (CourseClientDto c : courses) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(c.getCourseName() != null ? c.getCourseName() : c.getCourseCode());
                row.createCell(1).setCellValue(termName);
                if (amount != null) {
                    row.createCell(2).setCellValue(amount);
                }
            }
            for (int i = 0; i < 3; i++) sheet.autoSizeColumn(i);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw CustomException.badRequest("Failed to build template: " + e.getMessage());
        }
    }

    // Notify the student (in-app + email) that an invoice was issued. Best-effort: never fails the transaction.
    private void notifyStudentInvoiceIssued(Invoice invoice, BigDecimal total) {
        UUID studentUserId;
        try {
            studentUserId = UUID.fromString(invoice.getStudentId());
        } catch (Exception e) {
            log.warn("Skipping invoice notification — studentId '{}' is not a valid user id", invoice.getStudentId());
            return;
        }
        try {
            String currency = invoice.getCurrency() != null ? invoice.getCurrency() : "INR";
            notificationServiceClient.dispatch(DispatchNotificationRequest.builder()
                    .userId(studentUserId)
                    .eventType("INVOICE_ISSUED")
                    .title("New invoice issued")
                    .body("A new invoice (#" + invoice.getId() + ") of " + currency + " " + total
                            + " has been issued to your account"
                            + (invoice.getDueDate() != null ? ", due by " + invoice.getDueDate() : "")
                            + ". Please review it under Invoices.")
                    .build());
        } catch (Exception e) {
            log.warn("Failed to dispatch invoice notification for invoice {}: {}", invoice.getId(), e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoices(String studentId, String term, String status) {
        Specification<Invoice> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (studentId != null && !studentId.isBlank()) {
                predicates.add(cb.equal(root.get("studentId"), studentId));
            }
            if (term != null && !term.isBlank()) {
                predicates.add(cb.equal(root.get("termId"), term));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return invoiceRepository.findAll(spec).stream()
                .map(FinanceMapper::toInvoiceResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Long invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> CustomException.notFound("Invoice not found: " + invoiceId));
        return FinanceMapper.toInvoiceResponse(invoice);
    }

    @Transactional
    public InvoiceResponse voidInvoice(Long invoiceId, String actor) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> CustomException.notFound("Invoice not found: " + invoiceId));
        if (STATUS_VOID.equals(invoice.getStatus())) {
            throw CustomException.conflict("Invoice already voided: " + invoiceId);
        }

        BigDecimal remaining = invoice.getTotalAmount().subtract(invoice.getAmountPaid());
        invoice.setStatus(STATUS_VOID);
        invoiceRepository.save(invoice);

        StudentAccountBalance balance = getOrCreateBalance(invoice.getStudentId());
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            balance.setOutstandingBalance(balance.getOutstandingBalance().subtract(remaining));
            balance.setTotalInvoiced(balance.getTotalInvoiced().subtract(remaining));
            balanceRepository.save(balance);
        }

        writeLedgerEntry(invoice.getStudentId(), invoice.getId(), "ADJUSTMENT", remaining,
                "CREDIT", balance.getOutstandingBalance());

        log.info("[FINANCE_EVENT] action=INVOICE_VOID invoiceId={} studentId={} actor={}",
                invoice.getId(), invoice.getStudentId(), actor);

        return FinanceMapper.toInvoiceResponse(invoice);
    }

    // ── Payments ────────────────────────────────────────────────────────────

    @Transactional
    public PaymentResponse recordPayment(RecordPaymentRequest req, String actor) {
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw CustomException.badRequest("Payment amount must be positive");
        }

        Invoice invoice = invoiceRepository.findById(req.getInvoiceId())
                .orElseThrow(() -> CustomException.notFound("Invoice not found: " + req.getInvoiceId()));

        if (req.getExternalReference() != null && !req.getExternalReference().isBlank()) {
            paymentRepository.findByInvoiceIdAndExternalReference(invoice.getId(), req.getExternalReference())
                    .ifPresent(p -> {
                        throw CustomException.conflict(
                                "A payment with external reference '" + req.getExternalReference()
                                        + "' already exists for invoice " + invoice.getId());
                    });
        }

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setStudentId(invoice.getStudentId());
        payment.setAmount(req.getAmount());
        payment.setMethod(req.getMethod());
        payment.setExternalReference(req.getExternalReference());
        payment.setStatus("COMPLETED");
        payment.setPaidAt(LocalDateTime.now());
        Payment savedPayment = paymentRepository.save(payment);

        BigDecimal newAmountPaid = invoice.getAmountPaid().add(req.getAmount());
        invoice.setAmountPaid(newAmountPaid);
        if (newAmountPaid.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus(STATUS_PAID);
        } else {
            invoice.setStatus(STATUS_PARTIALLY_PAID);
        }
        invoiceRepository.save(invoice);

        StudentAccountBalance balance = getOrCreateBalance(invoice.getStudentId());
        balance.setTotalPaid(balance.getTotalPaid().add(req.getAmount()));
        balance.setOutstandingBalance(balance.getOutstandingBalance().subtract(req.getAmount()));
        balanceRepository.save(balance);

        writeLedgerEntry(invoice.getStudentId(), invoice.getId(), "PAYMENT_RECORDED",
                req.getAmount(), "CREDIT", balance.getOutstandingBalance());

        log.info("[FINANCE_EVENT] action=PAYMENT_RECORDED invoiceId={} studentId={} actor={}",
                invoice.getId(), invoice.getStudentId(), actor);

        return FinanceMapper.toPaymentResponse(savedPayment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listPayments(String studentId, Long invoiceId, String status) {
        Specification<Payment> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (studentId != null && !studentId.isBlank()) {
                predicates.add(cb.equal(root.get("studentId"), studentId));
            }
            if (invoiceId != null) {
                predicates.add(cb.equal(root.get("invoice").get("id"), invoiceId));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return paymentRepository.findAll(spec).stream()
                .map(FinanceMapper::toPaymentResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> CustomException.notFound("Payment not found: " + paymentId));
        return FinanceMapper.toPaymentResponse(payment);
    }

    // ── Refunds ─────────────────────────────────────────────────────────────

    @Transactional
    public RefundResponse createRefund(CreateRefundRequest req, String actor) {
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw CustomException.badRequest("Refund amount must be positive");
        }

        Payment payment = paymentRepository.findById(req.getPaymentId())
                .orElseThrow(() -> CustomException.notFound("Payment not found: " + req.getPaymentId()));

        Invoice invoice = invoiceRepository.findById(req.getInvoiceId())
                .orElseThrow(() -> CustomException.notFound("Invoice not found: " + req.getInvoiceId()));

        Refund refund = new Refund();
        refund.setPaymentId(payment.getId());
        refund.setInvoiceId(invoice.getId());
        refund.setAmount(req.getAmount());
        refund.setReason(req.getReason());
        refund.setStatus("PROCESSED");
        Refund savedRefund = refundRepository.save(refund);

        BigDecimal newAmountPaid = invoice.getAmountPaid().subtract(req.getAmount());
        if (newAmountPaid.compareTo(BigDecimal.ZERO) < 0) {
            newAmountPaid = BigDecimal.ZERO;
        }
        invoice.setAmountPaid(newAmountPaid);
        if (!STATUS_VOID.equals(invoice.getStatus())) {
            if (newAmountPaid.compareTo(BigDecimal.ZERO) <= 0) {
                invoice.setStatus(STATUS_ISSUED);
            } else if (newAmountPaid.compareTo(invoice.getTotalAmount()) >= 0) {
                invoice.setStatus(STATUS_PAID);
            } else {
                invoice.setStatus(STATUS_PARTIALLY_PAID);
            }
        }
        invoiceRepository.save(invoice);

        StudentAccountBalance balance = getOrCreateBalance(invoice.getStudentId());
        balance.setTotalPaid(balance.getTotalPaid().subtract(req.getAmount()));
        balance.setOutstandingBalance(balance.getOutstandingBalance().add(req.getAmount()));
        balanceRepository.save(balance);

        writeLedgerEntry(invoice.getStudentId(), invoice.getId(), "REFUND_PROCESSED",
                req.getAmount(), "DEBIT", balance.getOutstandingBalance());

        log.info("[FINANCE_EVENT] action=REFUND_PROCESSED invoiceId={} studentId={} actor={}",
                invoice.getId(), invoice.getStudentId(), actor);

        return FinanceMapper.toRefundResponse(savedRefund);
    }

    @Transactional(readOnly = true)
    public List<RefundResponse> listRefunds() {
        return refundRepository.findAll().stream()
                .map(FinanceMapper::toRefundResponse)
                .collect(Collectors.toList());
    }

    // ── Ledger / Balance ──────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> getStudentLedger(String studentId) {
        return ledgerEntryRepository.findByStudentIdOrderByIdAsc(studentId).stream()
                .map(FinanceMapper::toLedgerEntryResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BalanceResponse getStudentBalance(String studentId) {
        return balanceRepository.findByStudentId(studentId)
                .map(b -> BalanceResponse.builder()
                        .studentId(b.getStudentId())
                        .outstandingBalance(b.getOutstandingBalance())
                        .totalInvoiced(b.getTotalInvoiced())
                        .totalPaid(b.getTotalPaid())
                        .build())
                .orElseGet(() -> BalanceResponse.builder()
                        .studentId(studentId)
                        .outstandingBalance(BigDecimal.ZERO)
                        .totalInvoiced(BigDecimal.ZERO)
                        .totalPaid(BigDecimal.ZERO)
                        .build());
    }

    // ── Scholarships ──────────────────────────────────────────────────────────

    @Transactional
    public ScholarshipResponse applyScholarship(CreateScholarshipRequest req, String actor) {
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw CustomException.badRequest("Scholarship amount must be positive");
        }

        Scholarship scholarship = new Scholarship();
        scholarship.setStudentId(req.getStudentId());
        scholarship.setTermId(req.getTermId());
        scholarship.setType(req.getType());
        scholarship.setAmount(req.getAmount());
        scholarship.setDescription(req.getDescription());
        scholarship.setStatus("APPLIED");
        Scholarship saved = scholarshipRepository.save(scholarship);

        StudentAccountBalance balance = getOrCreateBalance(req.getStudentId());
        balance.setOutstandingBalance(balance.getOutstandingBalance().subtract(req.getAmount()));
        balanceRepository.save(balance);

        writeLedgerEntry(req.getStudentId(), null, "ADJUSTMENT", req.getAmount(),
                "CREDIT", balance.getOutstandingBalance());

        log.info("[FINANCE_EVENT] action=SCHOLARSHIP_APPLIED invoiceId={} studentId={} actor={}",
                (Object) null, req.getStudentId(), actor);

        return FinanceMapper.toScholarshipResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ScholarshipResponse> listScholarships() {
        return scholarshipRepository.findAll().stream()
                .map(FinanceMapper::toScholarshipResponse)
                .collect(Collectors.toList());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private StudentAccountBalance getOrCreateBalance(String studentId) {
        return balanceRepository.findByStudentId(studentId)
                .orElseGet(() -> {
                    StudentAccountBalance b = new StudentAccountBalance();
                    b.setStudentId(studentId);
                    b.setOutstandingBalance(BigDecimal.ZERO);
                    b.setTotalInvoiced(BigDecimal.ZERO);
                    b.setTotalPaid(BigDecimal.ZERO);
                    return b;
                });
    }

    private StudentAccountBalance upsertBalanceForInvoice(String studentId, BigDecimal amount) {
        StudentAccountBalance balance = getOrCreateBalance(studentId);
        balance.setTotalInvoiced(balance.getTotalInvoiced().add(amount));
        balance.setOutstandingBalance(balance.getOutstandingBalance().add(amount));
        return balanceRepository.save(balance);
    }

    private void writeLedgerEntry(String studentId, Long invoiceId, String action,
                                  BigDecimal amount, String entryType, BigDecimal balanceAfter) {
        LedgerEntry entry = new LedgerEntry();
        entry.setStudentId(studentId);
        entry.setInvoiceId(invoiceId);
        entry.setAction(action);
        entry.setAmount(amount);
        entry.setEntryType(entryType);
        entry.setBalanceAfter(balanceAfter);
        ledgerEntryRepository.save(entry);
    }
}
