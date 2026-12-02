package com.synapse.exam.repository;

import com.synapse.exam.entity.ProctorSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProctorSessionRepository extends JpaRepository<ProctorSession, Long> {
}
