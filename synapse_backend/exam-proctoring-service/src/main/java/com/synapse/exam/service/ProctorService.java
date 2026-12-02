package com.synapse.exam.service;

import com.synapse.exam.dto.request.ProctorSessionRequest;
import com.synapse.exam.dto.request.ProctorStudentRequest;
import com.synapse.exam.entity.Exam;
import com.synapse.exam.entity.ProctorSession;
import com.synapse.exam.entity.ProctorSessionStudent;
import com.synapse.exam.exception.CustomException;
import com.synapse.exam.repository.ExamRepository;
import com.synapse.exam.repository.ProctorSessionRepository;
import com.synapse.exam.repository.ProctorSessionStudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProctorService {

    private final ProctorSessionRepository sessionRepository;
    private final ProctorSessionStudentRepository sessionStudentRepository;
    private final ExamRepository examRepository;

    private String currentActor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }

    @Transactional
    public ProctorSession openSession(ProctorSessionRequest req) {
        Exam exam = examRepository.findById(req.getExamId())
                .orElseThrow(() -> CustomException.notFound("Exam not found: " + req.getExamId()));
        String proctorId = (req.getProctorId() != null && !req.getProctorId().isBlank())
                ? req.getProctorId() : currentActor();
        ProctorSession session = ProctorSession.builder()
                .exam(exam)
                .proctorId(proctorId)
                .windowId(req.getWindowId())
                .status("OPEN")
                .startedAt(LocalDateTime.now())
                .build();
        ProctorSession saved = sessionRepository.save(session);
        log.info("[EXAM_EVENT] action=PROCTOR_SESSION_OPEN examId={} sessionId={} actor={}",
                exam.getId(), saved.getId(), currentActor());
        return saved;
    }

    public ProctorSession getSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> CustomException.notFound("Proctor session not found: " + sessionId));
    }

    @Transactional
    public ProctorSessionStudent addStudent(Long sessionId, ProctorStudentRequest req) {
        ProctorSession session = getSession(sessionId);
        ProctorSessionStudent student = ProctorSessionStudent.builder()
                .proctorSession(session)
                .studentId(req.getStudentId())
                .attemptId(req.getAttemptId())
                .flagged(req.isFlagged())
                .note(req.getNote())
                .build();
        ProctorSessionStudent saved = sessionStudentRepository.save(student);
        log.info("[EXAM_EVENT] action=PROCTOR_ADD_STUDENT sessionId={} studentId={} actor={}",
                sessionId, req.getStudentId(), currentActor());
        return saved;
    }

    @Transactional
    public ProctorSession closeSession(Long sessionId) {
        ProctorSession session = getSession(sessionId);
        session.setStatus("CLOSED");
        session.setEndedAt(LocalDateTime.now());
        ProctorSession saved = sessionRepository.save(session);
        log.info("[EXAM_EVENT] action=PROCTOR_SESSION_CLOSE sessionId={} actor={}", sessionId, currentActor());
        return saved;
    }
}
