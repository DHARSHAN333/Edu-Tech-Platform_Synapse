package com.synapse.exam.repository;

import com.synapse.exam.entity.ExamResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {
    List<ExamResult> findByExamId(Long examId);

    List<ExamResult> findByStudentIdAndPublishedTrue(String studentId);
}
