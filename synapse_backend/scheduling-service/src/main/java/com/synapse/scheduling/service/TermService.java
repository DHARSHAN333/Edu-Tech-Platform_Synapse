package com.synapse.scheduling.service;

import com.synapse.scheduling.dto.request.CalendarUpdateRequest;
import com.synapse.scheduling.dto.request.TermRequest;
import com.synapse.scheduling.dto.response.CalendarEventResponse;
import com.synapse.scheduling.dto.response.TermResponse;
import com.synapse.scheduling.entity.Term;
import com.synapse.scheduling.entity.TermCalendar;
import com.synapse.scheduling.exception.CustomException;
import com.synapse.scheduling.repository.TermCalendarRepository;
import com.synapse.scheduling.repository.TermRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TermService {

    private final TermRepository termRepository;
    private final TermCalendarRepository calendarRepository;

    public List<TermResponse> listTerms() {
        return termRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public TermResponse createTerm(TermRequest req) {
        validateDates(req.getStartDate(), req.getEndDate());
        String status = req.getStatus() != null ? req.getStatus() : "PLANNED";
        if ("ACTIVE".equals(status)) {
            assertNoOtherActive(null);
        }
        Term term = Term.builder()
                .name(req.getName())
                .startDate(req.getStartDate())
                .endDate(req.getEndDate())
                .status(status)
                .amount(req.getAmount())
                .build();
        return toResponse(termRepository.save(term));
    }

    public TermResponse getTerm(Long termId) {
        return toResponse(findTerm(termId));
    }

    @Transactional
    public TermResponse updateTerm(Long termId, TermRequest req) {
        Term term = findTerm(termId);
        if (req.getName() != null) term.setName(req.getName());
        if (req.getStartDate() != null) term.setStartDate(req.getStartDate());
        if (req.getEndDate() != null) term.setEndDate(req.getEndDate());
        if (req.getAmount() != null) term.setAmount(req.getAmount());
        if (req.getStatus() != null) {
            assertValidTransition(term.getStatus(), req.getStatus());
            if ("ACTIVE".equals(req.getStatus()) && !"ACTIVE".equals(term.getStatus())) {
                assertNoOtherActive(termId);
            }
            term.setStatus(req.getStatus());
        }
        validateDates(term.getStartDate(), term.getEndDate());
        return toResponse(termRepository.save(term));
    }

    @Transactional
    public void deleteTerm(Long termId) {
        Term term = findTerm(termId);
        calendarRepository.deleteByTermId(termId);
        termRepository.delete(term);
    }

    // Only one term may be ACTIVE at a time; the current active term must be ended first.
    private void assertNoOtherActive(Long excludeId) {
        boolean otherActive = termRepository.findByStatus("ACTIVE").stream()
                .anyMatch(t -> excludeId == null || !t.getId().equals(excludeId));
        if (otherActive) {
            throw CustomException.badRequest(
                    "Another term is already active. Mark it completed before activating a new term.");
        }
    }

    private void validateDates(java.time.LocalDate start, java.time.LocalDate end) {
        if (start != null && end != null && !end.isAfter(start)) {
            throw CustomException.badRequest("End date must be after start date");
        }
    }

    // Allowed term lifecycle: PLANNED → ACTIVE → COMPLETED → ARCHIVED (or no-op to same status).
    private void assertValidTransition(String from, String to) {
        if (from == null || from.equals(to)) {
            return;
        }
        boolean allowed =
                ("PLANNED".equals(from) && "ACTIVE".equals(to))
                || ("ACTIVE".equals(from) && "COMPLETED".equals(to))
                || ("COMPLETED".equals(from) && "ARCHIVED".equals(to));
        if (!allowed) {
            throw CustomException.badRequest("Invalid term status transition: " + from + " → " + to);
        }
    }

    public List<CalendarEventResponse> getCalendar(Long termId) {
        findTerm(termId);
        return calendarRepository.findByTermId(termId).stream().map(this::toCalendarResponse).toList();
    }

    @Transactional
    public List<CalendarEventResponse> updateCalendar(Long termId, CalendarUpdateRequest req) {
        Term term = findTerm(termId);
        calendarRepository.deleteByTermId(termId);
        List<TermCalendar> saved = req.getEvents().stream()
                .map(e -> TermCalendar.builder()
                        .term(term)
                        .eventName(e.getEventName())
                        .eventDate(e.getEventDate())
                        .eventType(e.getEventType())
                        .description(e.getDescription())
                        .build())
                .map(calendarRepository::save)
                .toList();
        return saved.stream().map(this::toCalendarResponse).toList();
    }

    private Term findTerm(Long termId) {
        return termRepository.findById(termId)
                .orElseThrow(() -> CustomException.notFound("Term not found: " + termId));
    }

    private TermResponse toResponse(Term t) {
        return TermResponse.builder()
                .id(t.getId())
                .name(t.getName())
                .startDate(t.getStartDate())
                .endDate(t.getEndDate())
                .status(t.getStatus())
                .amount(t.getAmount())
                .build();
    }

    private CalendarEventResponse toCalendarResponse(TermCalendar c) {
        return CalendarEventResponse.builder()
                .id(c.getId())
                .termId(c.getTerm() != null ? c.getTerm().getId() : null)
                .eventName(c.getEventName())
                .eventDate(c.getEventDate())
                .eventType(c.getEventType())
                .description(c.getDescription())
                .build();
    }
}
