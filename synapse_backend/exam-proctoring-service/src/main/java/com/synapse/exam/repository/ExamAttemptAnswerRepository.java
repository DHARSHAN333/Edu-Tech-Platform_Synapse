package com.synapse.exam.repository;

import com.synapse.exam.entity.ExamAttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamAttemptAnswerRepository extends JpaRepository<ExamAttemptAnswer, Long> {
    List<ExamAttemptAnswer> findByAttemptId(Long attemptId);
}
