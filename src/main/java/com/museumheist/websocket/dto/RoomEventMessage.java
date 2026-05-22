package com.museumheist.websocket.dto;

import com.museumheist.room.dto.RoomResponse;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class RoomEventMessage {

    private RoomEventType type;

    private String roomCode;

    private String message;

    private RoomResponse room;

    private Instant timestamp;
}