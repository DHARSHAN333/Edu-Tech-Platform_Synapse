package com.synapse.scheduling.repository;

import com.synapse.scheduling.entity.TermCalendar;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TermCalendarRepository extends JpaRepository<TermCalendar, Long> {
    List<TermCalendar> findByTermId(Long termId);
    void deleteByTermId(Long termId);
}
