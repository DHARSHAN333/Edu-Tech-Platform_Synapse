package com.synapse.exam.repository;

import com.synapse.exam.entity.ProctorSessionStudent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProctorSessionStudentRepository extends JpaRepository<ProctorSessionStudent, Long> {
    List<ProctorSessionStudent> findByProctorSessionId(Long proctorSessionId);
}
