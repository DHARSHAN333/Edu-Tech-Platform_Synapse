package com.synapse.scheduling.repository;

import com.synapse.scheduling.entity.ScheduleOccurrence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ScheduleOccurrenceRepository extends JpaRepository<ScheduleOccurrence, Long> {
    List<ScheduleOccurrence> findByScheduleId(Long scheduleId);
    List<ScheduleOccurrence> findByRoomIdAndOccurrenceDate(Long roomId, LocalDate occurrenceDate);
    List<ScheduleOccurrence> findByOccurrenceDate(LocalDate occurrenceDate);
}
