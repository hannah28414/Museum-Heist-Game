package com.adv.heist.network.dto;

import lombok.Data;

import java.util.List;

@Data
public class GameStateMessage {

    private String type;

    private String roomCode;
    private List<TrapState> traps;
    private String phase;

    private String currentMap;

    private List<PlayerState> players;

    private List<Museum1GuardState> museum1Guards;

    private List<GuardState> guards;

    private List<LootItemState> lootItems;

    private LootState loot;

    private String winnerPlayerId;

    private boolean guardDistracted;

    private String guardDistractedByPlayerId;

    private boolean vaultLaserDisabled;

    private String laserButtonHeldByPlayerId;

    private String failureReason;

    private String timestamp;
}