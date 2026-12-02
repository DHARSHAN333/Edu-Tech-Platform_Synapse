package com.synapse.exam.service;

import com.synapse.exam.dto.request.AppealRequest;
import com.synapse.exam.dto.request.AppealResolveRequest;
import com.synapse.exam.entity.Exam;
import com.synapse.exam.entity.ExamAppeal;
import com.synapse.exam.exception.CustomException;
import com.synapse.exam.repository.ExamAppealRepository;
import com.synapse.exam.repository.ExamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class AppealService {

    private final ExamAppealRepository appealRepository;
    private final ExamRepository examRepository;

    private String currentActor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }

    @Transactional
    public ExamAppeal createAppeal(AppealRequest req) {
        Exam exam = examRepository.findById(req.getExamId())
                .orElseThrow(() -> CustomException.notFound("Exam not found: " + req.getExamId()));
        String studentId = (req.getStudentId() != null && !req.getStudentId().isBlank())
                ? req.getStudentId() : currentActor();
        ExamAppeal appeal = ExamAppeal.builder()
                .exam(exam)
                .resultId(req.getResultId())
                .studentId(studentId)
                .reason(req.getReason())
                .status("OPEN")
                .build();
        return appealRepository.save(appeal);
    }

    public List<ExamAppeal> listAppeals() {
        return appealRepository.findAll();
    }

    @Transactional
    public ExamAppeal resolveAppeal(Long appealId, AppealResolveRequest req) {
        ExamAppeal appeal = appealRepository.findById(appealId)
                .orElseThrow(() -> CustomException.notFound("Appeal not found: " + appealId));
        appeal.setStatus("RESOLVED");
        appeal.setResolution(req != null ? req.getResolution() : null);
        ExamAppeal saved = appealRepository.save(appeal);
        log.info("[EXAM_EVENT] action=APPEAL_RESOLVE appealId={} actor={}", appealId, currentActor());
        return saved;
    }
}
