package com.synapse.scheduling.repository;

import com.synapse.scheduling.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findByTermId(String termId);
    List<Schedule> findByCourseId(String courseId);
    List<Schedule> findByInstructorId(String instructorId);
    List<Schedule> findByRoomId(Long roomId);
}
