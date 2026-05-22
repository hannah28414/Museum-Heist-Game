package com.museumheist.game.dto;

import com.museumheist.game.GuardState;
import com.museumheist.game.LootItemState;
import com.museumheist.game.LootState;
import com.museumheist.game.Museum1GuardState;
import com.museumheist.game.PlayerState;
import com.museumheist.game.TrapState;
import com.museumheist.room.GamePhase;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class GameStateMessage {

    private String type;

    private String roomCode;

    private GamePhase phase;

    private String currentMap;

    private List<PlayerState> players;

    private List<Museum1GuardState> museum1Guards;

    private List<GuardState> guards;

    private List<LootItemState> lootItems;

    private LootState loot;

    private List<TrapState> traps;

    private String winnerPlayerId;

    private boolean guardDistracted;

    private String guardDistractedByPlayerId;

    private boolean vaultLaserDisabled;

    private String laserButtonHeldByPlayerId;

    private String failureReason;

    private Instant timestamp;
}