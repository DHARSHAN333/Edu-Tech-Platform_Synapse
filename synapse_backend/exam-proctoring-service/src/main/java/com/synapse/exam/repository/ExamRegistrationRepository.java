package com.synapse.exam.repository;

import com.synapse.exam.entity.ExamRegistration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRegistrationRepository extends JpaRepository<ExamRegistration, Long> {
    List<ExamRegistration> findByExamId(Long examId);

    boolean existsByExamIdAndStudentId(Long examId, String studentId);
}
