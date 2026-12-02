package com.synapse.scheduling.repository;

import com.synapse.scheduling.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByStatus(String status);
    List<Reservation> findByRequestedBy(String requestedBy);
    List<Reservation> findByRoomIdAndStatus(Long roomId, String status);
    List<Reservation> findByResourceIdAndStatus(Long resourceId, String status);
}
