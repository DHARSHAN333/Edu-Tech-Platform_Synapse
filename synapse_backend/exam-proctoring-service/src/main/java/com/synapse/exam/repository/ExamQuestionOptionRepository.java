package com.synapse.exam.repository;

import com.synapse.exam.entity.ExamQuestionOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamQuestionOptionRepository extends JpaRepository<ExamQuestionOption, Long> {
    List<ExamQuestionOption> findByQuestionId(Long questionId);
}
