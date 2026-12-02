package com.synapse.assignment.repository;

import com.synapse.assignment.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface QuestionRepository extends JpaRepository<Question, UUID> {

    List<Question> findByAssignmentIdOrderBySequenceNumber(UUID assignmentId);
}
