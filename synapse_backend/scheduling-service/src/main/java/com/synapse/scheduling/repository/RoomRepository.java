package com.synapse.scheduling.repository;

import com.synapse.scheduling.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
}
