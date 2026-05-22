package com.museumheist.game;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerState {

    private String playerId;

    private String playerName;

    private String characterId;

    private int spawnIndex;

    private String currentMap;

    private double x;

    private double y;

    private String animationState;

    private boolean carryingLoot;

    private boolean stunned;

    private boolean escaped;

    private boolean captured;

    private String capturedByGuardId;

    private long stunnedUntilEpochMs;
    private boolean connected;

    private boolean slowed;

    private long slowedUntilEpochMs;

    private long trapCooldownUntilEpochMs;
}