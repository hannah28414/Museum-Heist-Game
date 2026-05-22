package com.museumheist.room;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomPlayer {

    private String playerId;

    private String playerName;

    private String characterId;

    private boolean host;

    private boolean ready;

    private boolean connected;

    private int spawnIndex;

    private Instant joinedAt;
}