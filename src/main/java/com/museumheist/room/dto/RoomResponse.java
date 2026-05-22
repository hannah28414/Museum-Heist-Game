package com.museumheist.room.dto;

import com.museumheist.room.GamePhase;
import com.museumheist.room.RoomPlayer;
import com.museumheist.room.RoomStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RoomResponse {

    private String roomCode;

    private String hostPlayerId;

    private int playerCount;

    private int maxPlayers;

    private RoomStatus status;

    private GamePhase phase;

    private List<RoomPlayer> players;

    private boolean canStart;
}