package com.synapse.scheduling.service;

import com.synapse.scheduling.dto.request.ReservationRequest;
import com.synapse.scheduling.dto.response.ReservationResponse;
import com.synapse.scheduling.entity.Reservation;
import com.synapse.scheduling.exception.CustomException;
import com.synapse.scheduling.repository.ReservationRepository;
import com.synapse.scheduling.repository.ResourceRepository;
import com.synapse.scheduling.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_CANCELLED = "CANCELLED";

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final ResourceRepository resourceRepository;

    public List<ReservationResponse> listReservations(String status, String requestedBy) {
        List<Reservation> reservations;
        if (status != null) {
            reservations = reservationRepository.findByStatus(status);
        } else if (requestedBy != null) {
            reservations = reservationRepository.findByRequestedBy(requestedBy);
        } else {
            reservations = reservationRepository.findAll();
        }
        return reservations.stream().map(this::toResponse).toList();
    }

    @Transactional
    public ReservationResponse createReservation(ReservationRequest req, String requestedBy) {
        // endTime must be strictly after startTime.
        if (req.getEndTime() == null || req.getStartTime() == null
                || !req.getEndTime().isAfter(req.getStartTime())) {
            throw CustomException.badRequest("End time must be after start time");
        }

        // Reservations are room-only. Equipment reservations are no longer supported.
        String resourceType = req.getResourceType() == null ? "ROOM" : req.getResourceType().toUpperCase();
        if (!"ROOM".equals(resourceType)) {
            throw CustomException.badRequest("Only ROOM reservations are supported");
        }
        if (req.getRoomId() == null) {
            throw CustomException.badRequest("A room is required for a reservation");
        }

        // Referenced resource must exist when provided.
        if (req.getRoomId() != null && !roomRepository.existsById(req.getRoomId())) {
            throw CustomException.notFound("Room not found: " + req.getRoomId());
        }
        if (req.getResourceId() != null && !resourceRepository.existsById(req.getResourceId())) {
            throw CustomException.notFound("Resource not found: " + req.getResourceId());
        }

        // Conflict against APPROVED reservations for the same resource.
        List<String> conflicts = detectApprovedConflicts(req.getRoomId(), req.getResourceId(),
                req.getStartTime(), req.getEndTime(), null);
        if (!conflicts.isEmpty()) {
            throw CustomException.conflict("Reservation conflicts detected: " + String.join("; ", conflicts));
        }

        Reservation reservation = Reservation.builder()
                .resourceType(resourceType)
                .roomId(req.getRoomId())
                .resourceId(req.getResourceId())
                .requestedBy(requestedBy)
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .status(STATUS_PENDING)
                .purpose(req.getPurpose())
                .build();
        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse approve(Long reservationId, String actor) {
        Reservation reservation = findReservation(reservationId);
        List<String> conflicts = detectApprovedConflicts(reservation.getRoomId(), reservation.getResourceId(),
                reservation.getStartTime(), reservation.getEndTime(), reservation.getId());
        if (!conflicts.isEmpty()) {
            throw CustomException.conflict("Reservation conflicts detected: " + String.join("; ", conflicts));
        }
        reservation.setStatus(STATUS_APPROVED);
        reservation = reservationRepository.save(reservation);
        log.info("[SCHEDULING_EVENT] action=APPROVE_RESERVATION id={} actor={}", reservation.getId(), actor);
        return toResponse(reservation);
    }

    @Transactional
    public ReservationResponse reject(Long reservationId, String actor) {
        Reservation reservation = findReservation(reservationId);
        reservation.setStatus(STATUS_REJECTED);
        reservation = reservationRepository.save(reservation);
        log.info("[SCHEDULING_EVENT] action=REJECT_RESERVATION id={} actor={}", reservation.getId(), actor);
        return toResponse(reservation);
    }

    @Transactional
    public void cancel(Long reservationId, String actor) {
        Reservation reservation = findReservation(reservationId);
        reservation.setStatus(STATUS_CANCELLED);
        reservationRepository.save(reservation);
        log.info("[SCHEDULING_EVENT] action=CANCEL_RESERVATION id={} actor={}", reservation.getId(), actor);
    }

    private List<String> detectApprovedConflicts(Long roomId, Long resourceId,
                                                 LocalDateTime start, LocalDateTime end, Long excludeId) {
        List<String> conflicts = new ArrayList<>();
        List<Reservation> approved = new ArrayList<>();
        if (roomId != null) {
            approved.addAll(reservationRepository.findByRoomIdAndStatus(roomId, STATUS_APPROVED));
        }
        if (resourceId != null) {
            approved.addAll(reservationRepository.findByResourceIdAndStatus(resourceId, STATUS_APPROVED));
        }
        for (Reservation other : approved) {
            if (excludeId != null && excludeId.equals(other.getId())) {
                continue;
            }
            if (timeOverlaps(start, end, other.getStartTime(), other.getEndTime())) {
                conflicts.add("Reservation " + other.getId() + " overlaps "
                        + other.getStartTime() + " - " + other.getEndTime());
            }
        }
        return conflicts;
    }

    private boolean timeOverlaps(LocalDateTime s1, LocalDateTime e1, LocalDateTime s2, LocalDateTime e2) {
        if (s1 == null || e1 == null || s2 == null || e2 == null) return false;
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    private Reservation findReservation(Long reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> CustomException.notFound("Reservation not found: " + reservationId));
    }

    private ReservationResponse toResponse(Reservation r) {
        return ReservationResponse.builder()
                .id(r.getId())
                .resourceType(r.getResourceType())
                .roomId(r.getRoomId())
                .resourceId(r.getResourceId())
                .requestedBy(r.getRequestedBy())
                .startTime(r.getStartTime())
                .endTime(r.getEndTime())
                .status(r.getStatus())
                .purpose(r.getPurpose())
                .build();
    }
}
