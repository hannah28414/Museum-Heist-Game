package com.museumheist.room.dto;

import com.museumheist.room.GamePhase;
import com.museumheist.room.RoomPlayer;
import com.museumheist.room.RoomStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CreateRoomResponse {

    private String roomCode;

    private String hostPlayerId;

    private String hostIp;

    private int port;

    private int maxPlayers;

    private RoomStatus status;

    private GamePhase phase;

    private List<RoomPlayer> players;
}