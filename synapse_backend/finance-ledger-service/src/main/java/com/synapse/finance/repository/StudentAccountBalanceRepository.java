package com.synapse.finance.repository;

import com.synapse.finance.entity.StudentAccountBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentAccountBalanceRepository extends JpaRepository<StudentAccountBalance, Long> {

    Optional<StudentAccountBalance> findByStudentId(String studentId);
}
