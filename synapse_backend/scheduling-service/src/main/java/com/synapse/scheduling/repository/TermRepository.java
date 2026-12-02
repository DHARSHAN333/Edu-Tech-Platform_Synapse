package com.synapse.scheduling.repository;

import com.synapse.scheduling.entity.Term;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TermRepository extends JpaRepository<Term, Long> {
    List<Term> findByStatus(String status);
}
