package com.synapse.exam.repository;

import com.synapse.exam.entity.ExamWindow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ExamWindowRepository extends JpaRepository<ExamWindow, Long> {
    List<ExamWindow> findByExamId(Long examId);

    List<ExamWindow> findByExamIdAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
            Long examId, LocalDateTime start, LocalDateTime end);
}
