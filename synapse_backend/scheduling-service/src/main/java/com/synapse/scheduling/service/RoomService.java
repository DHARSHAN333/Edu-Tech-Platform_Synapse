package com.synapse.scheduling.service;

import com.synapse.scheduling.dto.request.RoomRequest;
import com.synapse.scheduling.dto.response.RoomResponse;
import com.synapse.scheduling.entity.Room;
import com.synapse.scheduling.exception.CustomException;
import com.synapse.scheduling.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;

    public List<RoomResponse> listRooms() {
        return roomRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public RoomResponse createRoom(RoomRequest req) {
        Room room = Room.builder()
                .name(req.getName())
                .code(req.getCode())
                .capacity(req.getCapacity())
                .building(req.getBuilding())
                .resourcesAvailable(req.getResourcesAvailable())
                .status(req.getStatus() != null ? req.getStatus() : "ACTIVE")
                .build();
        return toResponse(roomRepository.save(room));
    }

    public RoomResponse getRoom(Long roomId) {
        return toResponse(findRoom(roomId));
    }

    @Transactional
    public RoomResponse updateRoom(Long roomId, RoomRequest req) {
        Room room = findRoom(roomId);
        if (req.getName() != null) room.setName(req.getName());
        if (req.getCode() != null) room.setCode(req.getCode());
        if (req.getCapacity() != null) room.setCapacity(req.getCapacity());
        if (req.getBuilding() != null) room.setBuilding(req.getBuilding());
        if (req.getResourcesAvailable() != null) room.setResourcesAvailable(req.getResourcesAvailable());
        if (req.getStatus() != null) room.setStatus(req.getStatus());
        return toResponse(roomRepository.save(room));
    }

    private Room findRoom(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> CustomException.notFound("Room not found: " + roomId));
    }

    private RoomResponse toResponse(Room r) {
        return RoomResponse.builder()
                .id(r.getId())
                .name(r.getName())
                .code(r.getCode())
                .capacity(r.getCapacity())
                .building(r.getBuilding())
                .resourcesAvailable(r.getResourcesAvailable())
                .status(r.getStatus())
                .build();
    }
}
