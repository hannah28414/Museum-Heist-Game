package com.adv.heist.network.dto;

import lombok.Data;

@Data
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

    private boolean connected;

    private boolean slowed;

    private boolean captured;

    private String capturedByGuardId;

    private long slowedUntilEpochMs;

    private long stunnedUntilEpochMs;

    private long trapCooldownUntilEpochMs;
}