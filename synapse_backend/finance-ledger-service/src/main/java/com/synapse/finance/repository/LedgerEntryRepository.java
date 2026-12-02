package com.synapse.finance.repository;

import com.synapse.finance.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findByStudentIdOrderByIdAsc(String studentId);
}
