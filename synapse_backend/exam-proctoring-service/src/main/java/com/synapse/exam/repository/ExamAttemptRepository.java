package com.synapse.exam.repository;

import com.synapse.exam.entity.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    boolean existsByExamIdAndStudentIdAndStatus(Long examId, String studentId, String status);

    List<ExamAttempt> findByExamId(Long examId);
}
