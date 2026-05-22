package com.museumheist.room;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameRoom {

    private String roomCode;

    private String hostPlayerId;

    private int maxPlayers;

    private RoomStatus status;

    private GamePhase phase;

    private Map<String, RoomPlayer> players;

    private Instant createdAt;

    public int getPlayerCount() {
        if (players == null) {
            return 0;
        }

        return players.size();
    }

    public boolean isFull() {
        return getPlayerCount() >= maxPlayers;
    }

    public boolean hasMinimumPlayers() {
        return getPlayerCount() >= 2;
    }

    public boolean areAllPlayersReady() {
        if (players == null || players.isEmpty()) {
            return false;
        }

        return players.values()
                .stream()
                .allMatch(RoomPlayer::isReady);
    }

    public static GameRoom create(String roomCode, String hostPlayerId, RoomPlayer hostPlayer) {
        Map<String, RoomPlayer> players = new LinkedHashMap<>();
        players.put(hostPlayerId, hostPlayer);

        return GameRoom.builder()
                .roomCode(roomCode)
                .hostPlayerId(hostPlayerId)
                .maxPlayers(3)
                .status(RoomStatus.WAITING)
                .phase(GamePhase.WAITING_LOBBY)
                .players(players)
                .createdAt(Instant.now())
                .build();
    }
}