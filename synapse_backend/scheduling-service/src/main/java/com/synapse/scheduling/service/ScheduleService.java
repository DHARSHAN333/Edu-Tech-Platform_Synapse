package com.synapse.scheduling.service;

import com.synapse.scheduling.dto.request.ScheduleRequest;
import com.synapse.scheduling.dto.response.ScheduleOccurrenceResponse;
import com.synapse.scheduling.dto.response.ScheduleResponse;
import com.synapse.scheduling.dto.response.ValidationResultResponse;
import com.synapse.scheduling.entity.Room;
import com.synapse.scheduling.entity.Schedule;
import com.synapse.scheduling.entity.ScheduleOccurrence;
import com.synapse.scheduling.exception.CustomException;
import com.synapse.scheduling.repository.RoomRepository;
import com.synapse.scheduling.repository.ScheduleOccurrenceRepository;
import com.synapse.scheduling.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleOccurrenceRepository occurrenceRepository;
    private final RoomRepository roomRepository;

    public List<ScheduleResponse> listSchedules(String termId, String courseId, String instructorId, Long roomId) {
        List<Schedule> schedules;
        if (termId != null) {
            schedules = scheduleRepository.findByTermId(termId);
        } else if (courseId != null) {
            schedules = scheduleRepository.findByCourseId(courseId);
        } else if (instructorId != null) {
            schedules = scheduleRepository.findByInstructorId(instructorId);
        } else if (roomId != null) {
            schedules = scheduleRepository.findByRoomId(roomId);
        } else {
            schedules = scheduleRepository.findAll();
        }
        return schedules.stream().map(s -> toResponse(s, false)).toList();
    }

    public ScheduleResponse getSchedule(Long scheduleId) {
        return toResponse(findSchedule(scheduleId), true);
    }

    @Transactional
    public ScheduleResponse createSchedule(ScheduleRequest req, String actor) {
        validateTimes(req.getStartTime(), req.getEndTime());
        validateDates(req.getStartDate(), req.getEndDate());
        Room room = roomRepository.findById(req.getRoomId())
                .orElseThrow(() -> CustomException.notFound("Room not found: " + req.getRoomId()));

        List<LocalDate> dates = expandDates(req);

        // Conflict check against existing occurrences for room or instructor.
        List<String> conflicts = detectConflicts(dates, req.getStartTime(), req.getEndTime(),
                req.getRoomId(), req.getInstructorId(), null);
        if (!conflicts.isEmpty()) {
            throw CustomException.conflict("Schedule conflicts detected: " + String.join("; ", conflicts));
        }

        Schedule schedule = Schedule.builder()
                .termId(req.getTermId())
                .courseId(req.getCourseId())
                .instructorId(req.getInstructorId())
                .room(room)
                .title(req.getTitle())
                .dayOfWeek(req.getDayOfWeek())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .recurrenceRule(req.getRecurrenceRule())
                .startDate(req.getStartDate())
                .endDate(req.getEndDate())
                .build();
        schedule = scheduleRepository.save(schedule);

        for (LocalDate date : dates) {
            occurrenceRepository.save(ScheduleOccurrence.builder()
                    .schedule(schedule)
                    .occurrenceDate(date)
                    .startTime(req.getStartTime())
                    .endTime(req.getEndTime())
                    .roomId(req.getRoomId())
                    .build());
        }

        log.info("[SCHEDULING_EVENT] action=CREATE_SCHEDULE id={} actor={}", schedule.getId(), actor);
        return toResponse(schedule, true);
    }

    private void validateTimes(LocalTime start, LocalTime end) {
        if (start != null && end != null && !end.isAfter(start)) {
            throw CustomException.badRequest("End time must be after start time");
        }
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw CustomException.badRequest("End date must not be before start date");
        }
    }

    @Transactional
    public ScheduleResponse updateSchedule(Long scheduleId, ScheduleRequest req, String actor) {
        Schedule schedule = findSchedule(scheduleId);
        if (req.getRoomId() != null) {
            Room room = roomRepository.findById(req.getRoomId())
                    .orElseThrow(() -> CustomException.notFound("Room not found: " + req.getRoomId()));
            schedule.setRoom(room);
        }
        if (req.getTermId() != null) schedule.setTermId(req.getTermId());
        if (req.getCourseId() != null) schedule.setCourseId(req.getCourseId());
        if (req.getInstructorId() != null) schedule.setInstructorId(req.getInstructorId());
        if (req.getTitle() != null) schedule.setTitle(req.getTitle());
        if (req.getDayOfWeek() != null) schedule.setDayOfWeek(req.getDayOfWeek());
        if (req.getStartTime() != null) schedule.setStartTime(req.getStartTime());
        if (req.getEndTime() != null) schedule.setEndTime(req.getEndTime());
        if (req.getRecurrenceRule() != null) schedule.setRecurrenceRule(req.getRecurrenceRule());
        if (req.getStartDate() != null) schedule.setStartDate(req.getStartDate());
        if (req.getEndDate() != null) schedule.setEndDate(req.getEndDate());
        validateTimes(schedule.getStartTime(), schedule.getEndTime());
        validateDates(schedule.getStartDate(), schedule.getEndDate());
        schedule = scheduleRepository.save(schedule);

        log.info("[SCHEDULING_EVENT] action=UPDATE_SCHEDULE id={} actor={}", schedule.getId(), actor);
        return toResponse(schedule, true);
    }

    public ValidationResultResponse validateSchedule(Long scheduleId) {
        Schedule schedule = findSchedule(scheduleId);
        List<ScheduleOccurrence> occurrences = occurrenceRepository.findByScheduleId(scheduleId);
        List<LocalDate> dates = occurrences.stream().map(ScheduleOccurrence::getOccurrenceDate).toList();
        Long roomId = schedule.getRoom() != null ? schedule.getRoom().getId() : null;
        List<String> conflicts = detectConflicts(dates, schedule.getStartTime(), schedule.getEndTime(),
                roomId, schedule.getInstructorId(), scheduleId);
        return ValidationResultResponse.builder()
                .valid(conflicts.isEmpty())
                .conflicts(conflicts)
                .build();
    }

    /**
     * Expand recurrence into concrete dates.
     * WEEKLY -> all dates between start_date and end_date matching day_of_week.
     * DAILY  -> every date between start_date and end_date.
     * NONE/other -> single occurrence on start_date.
     */
    private List<LocalDate> expandDates(ScheduleRequest req) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate start = req.getStartDate();
        LocalDate end = req.getEndDate();
        String rule = req.getRecurrenceRule() != null ? req.getRecurrenceRule().toUpperCase() : "NONE";

        if (start == null) {
            return dates;
        }
        if ("WEEKLY".equals(rule)) {
            if (end == null) end = start;
            DayOfWeek dow = parseDayOfWeek(req.getDayOfWeek());
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                if (dow == null || d.getDayOfWeek() == dow) {
                    dates.add(d);
                }
            }
        } else if ("DAILY".equals(rule)) {
            if (end == null) end = start;
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                dates.add(d);
            }
        } else {
            dates.add(start);
        }
        return dates;
    }

    private DayOfWeek parseDayOfWeek(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return DayOfWeek.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Detect overlapping occurrences (same room OR same instructor) on the same dates/time.
     * excludeScheduleId is ignored when null.
     */
    private List<String> detectConflicts(List<LocalDate> dates, LocalTime startTime, LocalTime endTime,
                                         Long roomId, String instructorId, Long excludeScheduleId) {
        List<String> conflicts = new ArrayList<>();
        for (LocalDate date : dates) {
            List<ScheduleOccurrence> existing = occurrenceRepository.findByOccurrenceDate(date);
            for (ScheduleOccurrence occ : existing) {
                Schedule occSchedule = occ.getSchedule();
                if (excludeScheduleId != null && occSchedule != null
                        && excludeScheduleId.equals(occSchedule.getId())) {
                    continue;
                }
                if (!timeOverlaps(startTime, endTime, occ.getStartTime(), occ.getEndTime())) {
                    continue;
                }
                boolean sameRoom = roomId != null && roomId.equals(occ.getRoomId());
                boolean sameInstructor = instructorId != null && occSchedule != null
                        && instructorId.equals(occSchedule.getInstructorId());
                if (sameRoom) {
                    conflicts.add("Room " + roomId + " is already booked on " + date
                            + " " + occ.getStartTime() + "-" + occ.getEndTime());
                } else if (sameInstructor) {
                    conflicts.add("Instructor " + instructorId + " is already scheduled on " + date
                            + " " + occ.getStartTime() + "-" + occ.getEndTime());
                }
            }
        }
        return conflicts;
    }

    private boolean timeOverlaps(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        if (s1 == null || e1 == null || s2 == null || e2 == null) return false;
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    private Schedule findSchedule(Long scheduleId) {
        return scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> CustomException.notFound("Schedule not found: " + scheduleId));
    }

    private ScheduleResponse toResponse(Schedule s, boolean includeOccurrences) {
        List<ScheduleOccurrenceResponse> occ = null;
        if (includeOccurrences) {
            occ = occurrenceRepository.findByScheduleId(s.getId()).stream()
                    .map(o -> ScheduleOccurrenceResponse.builder()
                            .id(o.getId())
                            .scheduleId(s.getId())
                            .occurrenceDate(o.getOccurrenceDate())
                            .startTime(o.getStartTime())
                            .endTime(o.getEndTime())
                            .roomId(o.getRoomId())
                            .build())
                    .toList();
        }
        return ScheduleResponse.builder()
                .id(s.getId())
                .termId(s.getTermId())
                .courseId(s.getCourseId())
                .instructorId(s.getInstructorId())
                .roomId(s.getRoom() != null ? s.getRoom().getId() : null)
                .title(s.getTitle())
                .dayOfWeek(s.getDayOfWeek())
                .startTime(s.getStartTime())
                .endTime(s.getEndTime())
                .recurrenceRule(s.getRecurrenceRule())
                .startDate(s.getStartDate())
                .endDate(s.getEndDate())
                .occurrences(occ)
                .build();
    }
}
