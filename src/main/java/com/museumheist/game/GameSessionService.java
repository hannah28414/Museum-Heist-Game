package com.museumheist.game;

import com.museumheist.game.dto.AttackRequest;
import com.museumheist.game.dto.CollectLootRequest;
import com.museumheist.game.dto.DropTrapRequest;
import com.museumheist.game.dto.GameStateMessage;
import com.museumheist.game.dto.GuardDistractRequest;
import com.museumheist.game.dto.LaserButtonRequest;
import com.museumheist.game.dto.PickupLootRequest;
import com.museumheist.game.dto.PlayerInputMessage;
import com.museumheist.room.GamePhase;
import com.museumheist.room.GameRoom;
import com.museumheist.room.RoomPlayer;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class GameSessionService {

    private static final double PLAYER_SPEED = 3.5;
    private static final double BETRAYAL_ESCAPE_SPEED = 4.0;

    private static final double PLAYER_WIDTH = 30.0;
    private static final double PLAYER_HEIGHT = 30.0;

    private static final double GUARD_WIDTH = 30.0;
    private static final double GUARD_HEIGHT = 30.0;

    private static final double ATTACK_RANGE = 80.0;
    private static final double PICKUP_RANGE = 80.0;
    private static final double LOOT_COLLECT_RANGE = 70.0;

    private static final double BANANA_TRIGGER_RANGE = 36.0;
    private static final long BANANA_STUN_DURATION_MS = 2_000L;
    private static final long TRAP_DROP_COOLDOWN_MS = 5_000L;

    private static final double SLOWED_SPEED_MULTIPLIER = 0.45;

    private static final double GUARD_CATCH_RANGE = 55.0;
    private static final double GUARD_PATROL_SPEED = 2.0;

    private static final double BETRAYAL_GUARD_CHASE_SPEED = 4.4;
    private static final double BETRAYAL_GUARD_CATCH_RANGE = 46.0;

    private static final double MUSEUM_1_BETRAYAL_GUARD_CHASE_SPEED = 4.0;
    private static final double MUSEUM_1_BETRAYAL_GUARD_CATCH_RANGE = 50.0;

    private static final int CHASE_GRID_SIZE = 32;
    private static final long CHASE_PATH_RECALC_INTERVAL_MS = 300L;

    private static final String MAP_1 = "museum_1.tmx";
    private static final String MAP_2 = "museum_2.tmx";

    private static final double MAP_1_WIDTH = 1024.0;
    private static final double MAP_1_HEIGHT = 2080.0;

    private static final double MAP_2_WIDTH = 1280.0;
    private static final double MAP_2_HEIGHT = 1088.0;

    private static final double MUSEUM_1_GUARD_DISTRACT_RANGE = 110.0;
    private static final double MUSEUM_1_GUARD_FRONT_HALF_WIDTH = 125.0;
    private static final double MUSEUM_1_GUARD_FRONT_DEPTH = 170.0;
    private static final double MUSEUM_1_GUARD_SAFE_APPROACH_MARGIN = 35.0;

    private static final CollisionRect MAP_1_ENTER_2_DOOR =
            new CollisionRect(486, 134, 58, 60);

    private static final CollisionRect MAP_2_RETURN_TO_MAP_1_DOOR =
            new CollisionRect(1.33333, 768, 60, 224);

    private static final CollisionRect MAP_1_FINAL_EXIT_DOOR =
            new CollisionRect(446.5, 2048, 131.5, 31.5);

    private static final CollisionRect MAP_2_LASER_BUTTON =
            new CollisionRect(492, 439, 35, 24);

    private static final double LASER_BUTTON_INTERACTION_RANGE = 110.0;

    private static final List<CollisionRect> MAP_2_LASER_RECTS = List.of(
            new CollisionRect(858.667, 172, 6, 340.667),
            new CollisionRect(923.333, 172, 5.33333, 340.667),
            new CollisionRect(1114.67, 172.667, 6, 340),
            new CollisionRect(1180, 172, 4.66667, 340),
            new CollisionRect(820.667, 223.333, 407.333, 4.66667),
            new CollisionRect(820.667, 287.333, 407.333, 5.33333),
            new CollisionRect(821.333, 350.667, 406.667, 5.33333),
            new CollisionRect(820, 415.333, 409.333, 4.66667),
            new CollisionRect(820.667, 478, 408, 6.66667)
    );

    private static final List<PatrolPoint> MUSEUM_2_GUARD_1_PATROL = List.of(
            new PatrolPoint(272, 269.333),
            new PatrolPoint(272, 430),
            new PatrolPoint(420, 430),
            new PatrolPoint(420, 269.333)
    );

    private static final List<PatrolPoint> MUSEUM_2_GUARD_2_PATROL = List.of(
            new PatrolPoint(1166.67, 817.333),
            new PatrolPoint(1166.67, 930),
            new PatrolPoint(1040, 930),
            new PatrolPoint(1040, 817.333)
    );

    private static final double BETRAYAL_PLAYER_SPAWN_1_X = 820.0;
    private static final double BETRAYAL_PLAYER_SPAWN_1_Y = 850.0;
    private static final double BETRAYAL_PLAYER_SPAWN_2_X = 860.0;
    private static final double BETRAYAL_PLAYER_SPAWN_2_Y = 850.0;
    private static final double BETRAYAL_PLAYER_SPAWN_3_X = 900.0;
    private static final double BETRAYAL_PLAYER_SPAWN_3_Y = 850.0;
    private static final double BETRAYAL_GUARD_1_START_X = 1020.0;
    private static final double BETRAYAL_GUARD_1_START_Y = 270.0;
    private static final double BETRAYAL_GUARD_2_START_X = 1110.0;
    private static final double BETRAYAL_GUARD_2_START_Y = 270.0;

    private static final List<CollisionRect> MUSEUM_1_COLLISION_RECTS = List.of(
            new CollisionRect(1, 2, 188, 575), new CollisionRect(191, 3, 256, 155),
            new CollisionRect(577, 4, 290, 154), new CollisionRect(872, 2, 151, 593),
            new CollisionRect(576, 2050.67, 448, 28), new CollisionRect(0, 2047, 447, 31),
            new CollisionRect(1, 1537, 124, 508), new CollisionRect(578, 1648, 317, 269),
            new CollisionRect(578, 1546, 318, 98), new CollisionRect(127, 1538, 320, 110),
            new CollisionRect(4, 1343, 440, 125), new CollisionRect(577, 1346, 385, 126),
            new CollisionRect(577, 1155, 356, 122), new CollisionRect(2, 1154, 445, 123),
            new CollisionRect(258, 1063, 120, 84), new CollisionRect(2, 959, 377, 102),
            new CollisionRect(89, 1061, 37, 93), new CollisionRect(174, 1083, 36, 37),
            new CollisionRect(815, 1086, 35, 36), new CollisionRect(646, 1061, 121, 82),
            new CollisionRect(642, 962, 313, 97), new CollisionRect(898, 1060, 60, 95),
            new CollisionRect(961, 962, 66, 1089), new CollisionRect(587, 1270, 42, 33),
            new CollisionRect(401, 1272, 35, 30), new CollisionRect(261, 772, 103, 183),
            new CollisionRect(333, 577, 97, 188), new CollisionRect(587, 577, 100, 187),
            new CollisionRect(652, 777, 109, 180), new CollisionRect(192, 520, 62, 439),
            new CollisionRect(762, 516, 108, 444), new CollisionRect(704, 261, 161, 185),
            new CollisionRect(153, 258, 165, 188), new CollisionRect(430.667, 576.667, 39.3333, 127.333),
            new CollisionRect(554, 578, 34, 123.333), new CollisionRect(446, 3, 26, 186),
            new CollisionRect(553, 4, 23, 185), new CollisionRect(88, 1280, 39, 62),
            new CollisionRect(896, 1280, 42, 65), new CollisionRect(2, 1468, 61, 70),
            new CollisionRect(590.667, 1470, 34, 28.6667), new CollisionRect(399.333, 1467.33, 34.6667, 31.3333),
            new CollisionRect(897, 1918, 56, 129), new CollisionRect(473, 6, 80, 61),
            new CollisionRect(576, 384.5, 123.5, 63.5), new CollisionRect(319, 384.5, 125, 62.5),
            new CollisionRect(158, 1812.5, 195.5, 77), new CollisionRect(384, 1656, 64.6667, 105.333),
            new CollisionRect(588.667, 515.333, 114, 62.6667), new CollisionRect(704.667, 516, 56, 23.3333),
            new CollisionRect(320, 514.667, 112, 60), new CollisionRect(256.667, 516, 62.6667, 24.6667),
            new CollisionRect(136, 1670.67, 245.333, 91.3333)
    );

    private static final List<CollisionRect> MUSEUM_2_COLLISION_RECTS = List.of(
            new CollisionRect(1217.33, 1.33333, 62.6667, 1084.67), new CollisionRect(56.5, 0, 74.1667, 758.667),
            new CollisionRect(124.5, 188, 334.167, 65.3333), new CollisionRect(459.333, 188, 101.333, 46.6667),
            new CollisionRect(561.333, 188.667, 80.6667, 66), new CollisionRect(640, 0.5, 189.333, 508.833),
            new CollisionRect(830, 2, 141, 187), new CollisionRect(1075, 0.5, 141, 191.5),
            new CollisionRect(1090, 704, 62, 61), new CollisionRect(896, 710, 58, 53),
            new CollisionRect(641, 704, 63, 62), new CollisionRect(450, 704, 62, 61),
            new CollisionRect(259, 704, 61, 61), new CollisionRect(307.75, 517.333, 154.25, 185.917),
            new CollisionRect(132, 700, 123, 68), new CollisionRect(829.5, 189.5, 388.5, 6.5),
            new CollisionRect(2.66667, 0, 56, 765.333), new CollisionRect(0, 990.667, 62.6667, 96),
            new CollisionRect(60, 1057.33, 1093.33, 28), new CollisionRect(136.667, 968.667, 108.667, 49.3333),
            new CollisionRect(265.333, 959.333, 50, 60), new CollisionRect(455.333, 967.333, 236.667, 51.3333),
            new CollisionRect(715.333, 967.333, 48.6667, 51.3333), new CollisionRect(968, 968, 108.667, 50.6667),
            new CollisionRect(1097.33, 967.333, 48, 54), new CollisionRect(452.667, 385.333, 118.667, 52.6667),
            new CollisionRect(512.25, 591, 22.75, 111.75), new CollisionRect(616.25, 599.5, 24.75, 103.5),
            new CollisionRect(959, 592.333, 23.6667, 111), new CollisionRect(1064.67, 594, 24, 108.667),
            new CollisionRect(702.5, 515, 201, 187.5), new CollisionRect(904.5, 515, 55.5, 25.5),
            new CollisionRect(1086.5, 514, 65, 26), new CollisionRect(1151, 516.5, 65, 185),
            new CollisionRect(460, 516, 51.3333, 186), new CollisionRect(256, 518, 50, 184.667),
            new CollisionRect(902.667, 542, 55.3333, 167.333), new CollisionRect(1088.67, 542.667, 61.3333, 160)
    );

    private final SimpMessagingTemplate messagingTemplate;

    private final Map<String, GameSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, Map<String, ChasePathState>> chaseMemory = new ConcurrentHashMap<>();

    private final Random random = new Random();

    private record CollisionRect(double x, double y, double width, double height) {
    }

    private record PatrolPoint(double x, double y) {
    }

    private record GridCell(int col, int row) {
    }

    private static class ChasePathState {
        private String targetPlayerId;
        private GridCell targetCell;
        private List<GridCell> path = new ArrayList<>();
        private int pathIndex = 0;
        private long lastCalculatedAt = 0;
    }

    @Scheduled(fixedRate = 100)
    public void updateGuardLoop() {
        for (GameSession session : sessions.values()) {
            if (session.getPhase() == GamePhase.GAME_OVER) {
                continue;
            }

            updateAllPlayerTimedStatuses(session);
            updateGuardStunStatuses(session);

            updateMuseum2Guards(session);

            if (session.getPhase() == GamePhase.BETRAYAL_ESCAPE) {
                updateMuseum1GuardsChasingPlayers(session);
                checkMuseum1BetrayalGuardCatch(session);
            }

            checkMuseum2GuardCatch(session);
            checkGuardTrapCollisions(session);

            broadcastGameState(session);
        }
    }

    private void updateGuardStunStatuses(GameSession session) {
        long now = System.currentTimeMillis();

        if (session.getGuards() != null) {
            for (GuardState g : session.getGuards()) {
                if ("STUNNED".equals(g.getState()) && g.getStunnedUntilEpochMs() <= now) {
                    g.setState(session.getPhase() == GamePhase.BETRAYAL_ESCAPE ? "CHASING" : "PATROLLING");
                }
            }
        }

        if (session.getMuseum1Guards() != null) {
            for (Museum1GuardState g : session.getMuseum1Guards()) {
                if ("STUNNED".equals(g.getState()) && g.getStunnedUntilEpochMs() <= now) {
                    g.setState(session.getPhase() == GamePhase.BETRAYAL_ESCAPE ? "CHASING" : "ACTIVE");
                }
            }
        }
    }

    public GameSession createSessionFromRoom(GameRoom room) {
        GameSession session = GameSession.create(room.getRoomCode(), room.getPhase());

        session.setCurrentMap(MAP_1);
        session.setMuseum1Guards(createMuseum1Guards());

        for (RoomPlayer roomPlayer : room.getPlayers().values()) {
            PlayerState playerState = PlayerState.builder()
                    .playerId(roomPlayer.getPlayerId())
                    .playerName(roomPlayer.getPlayerName())
                    .characterId(roomPlayer.getCharacterId())
                    .spawnIndex(roomPlayer.getSpawnIndex())
                    .currentMap(MAP_1)
                    .x(getMuseum1SpawnX(roomPlayer.getSpawnIndex()))
                    .y(getMuseum1SpawnY(roomPlayer.getSpawnIndex()))
                    .animationState("IDLE")
                    .carryingLoot(false)
                    .stunned(false)
                    .escaped(false)
                    .connected(roomPlayer.isConnected())
                    .slowed(false)
                    .captured(false)
                    .capturedByGuardId(null)
                    .slowedUntilEpochMs(0)
                    .stunnedUntilEpochMs(0)
                    .trapCooldownUntilEpochMs(0)
                    .build();

            session.getPlayers().put(roomPlayer.getPlayerId(), playerState);
        }

        sessions.put(room.getRoomCode(), session);
        broadcastGameState(session);

        return session;
    }

    public GameSession getSession(String roomCode) {
        GameSession session = sessions.get(roomCode);
        if (session == null) throw new IllegalArgumentException("Game session not found.");
        return session;
    }

    public GameSession changePhase(String roomCode, GamePhase phase) {
        GameSession session = getSession(roomCode);
        session.setPhase(phase);
        broadcastGameState(session);
        return session;
    }

    public void handlePlayerInput(PlayerInputMessage inputMessage) {
        GameSession session = getSession(inputMessage.getRoomCode());

        if (!isMovementAllowed(session.getPhase())) return;

        PlayerState player = session.getPlayers().get(inputMessage.getPlayerId());
        if (player == null) throw new IllegalArgumentException("Player not found in game session.");

        updatePlayerTimedStatus(player);

        if (player.isCaptured() || player.isEscaped() || player.isStunned()) {
            broadcastGameState(session);
            return;
        }

        movePlayer(session, player, inputMessage);
        checkMuseum1GuardCatch(session);

        if (session.getPhase() == GamePhase.GAME_OVER) {
            broadcastGameState(session);
            return;
        }

        applyMapTransitionRules(session, player);

        if (session.getPhase() == GamePhase.GAME_OVER) {
            broadcastGameState(session);
            return;
        }

        applyLaserDangerRules(session, player);

        if (session.getPhase() == GamePhase.GAME_OVER) {
            broadcastGameState(session);
            return;
        }

        checkMuseum2GuardCatch(session);
        broadcastGameState(session);
    }

    private void movePlayer(GameSession session, PlayerState player, PlayerInputMessage inputMessage) {
        double currentX = player.getX();
        double currentY = player.getY();
        double targetX = currentX;
        double targetY = currentY;
        double speed = getSpeedForPlayer(session, player);

        if (inputMessage.isUp()) targetY -= speed;
        if (inputMessage.isDown()) targetY += speed;
        if (inputMessage.isLeft()) targetX -= speed;
        if (inputMessage.isRight()) targetX += speed;

        double finalX = currentX;
        double finalY = currentY;

        String mapName = getEffectiveMapForPlayer(session, player);

        if (canMoveTo(mapName, targetX, currentY)) finalX = targetX;
        if (canMoveTo(mapName, finalX, targetY)) finalY = targetY;

        player.setX(finalX);
        player.setY(finalY);
        player.setAnimationState(resolveAnimationState(inputMessage));

        if (player.isCarryingLoot()) {
            session.getLoot().setX(finalX);
            session.getLoot().setY(finalY);
            session.getLoot().setCurrentMap(player.getCurrentMap());
        }

        checkTrapCollisionForPlayer(session, player);
    }

    public GameSession distractGuard(String roomCode, GuardDistractRequest request) {
        GameSession session = getSession(roomCode);
        if (session.getPhase() != GamePhase.COOP_HEIST) throw new IllegalStateException("Guard distraction is only available during COOP_HEIST.");

        PlayerState player = session.getPlayers().get(request.getPlayerId());
        if (player == null) throw new IllegalArgumentException("Player not found.");
        if (!MAP_1.equals(player.getCurrentMap())) throw new IllegalStateException("Museum 1 guard distraction is only available in museum_1.");
        if (player.isStunned() || player.isEscaped() || player.isCaptured()) throw new IllegalStateException("Player cannot distract guard right now.");

        releaseMuseum1GuardHeldByPlayer(session, player.getPlayerId());

        Museum1GuardState nearestGuard = findNearestActiveMuseum1GuardInRange(session, player, MUSEUM_1_GUARD_DISTRACT_RANGE);
        if (nearestGuard == null) throw new IllegalStateException("No active guard is close enough to distract.");

        nearestGuard.setState("DISTRACTED");
        nearestGuard.setDistractedByPlayerId(player.getPlayerId());

        session.setGuardDistracted(true);
        session.setGuardDistractedByPlayerId(player.getPlayerId());
        session.setGuardDistractedAt(Instant.now());

        broadcastGameState(session);
        return session;
    }

    public GameSession releaseGuard(String roomCode, GuardDistractRequest request) {
        GameSession session = getSession(roomCode);
        PlayerState player = session.getPlayers().get(request.getPlayerId());
        if (player == null) throw new IllegalArgumentException("Player not found.");

        releaseMuseum1GuardHeldByPlayer(session, player.getPlayerId());

        session.setGuardDistracted(false);
        session.setGuardDistractedByPlayerId(null);
        session.setGuardDistractedAt(null);

        broadcastGameState(session);
        return session;
    }

    private void releaseMuseum1GuardHeldByPlayer(GameSession session, String playerId) {
        if (session.getMuseum1Guards() == null) return;
        for (Museum1GuardState guard : session.getMuseum1Guards()) {
            if (guard != null && "DISTRACTED".equals(guard.getState()) && playerId.equals(guard.getDistractedByPlayerId())) {
                guard.setState("ACTIVE");
                guard.setDistractedByPlayerId(null);
            }
        }
    }

    public GameSession holdLaserButton(String roomCode, LaserButtonRequest request) {
        GameSession session = getSession(roomCode);
        PlayerState player = session.getPlayers().get(request.getPlayerId());
        if (player == null) throw new IllegalArgumentException("Player not found.");
        if (!MAP_2.equals(player.getCurrentMap())) throw new IllegalStateException("Player is not in museum_2.");
        if (player.isStunned() || player.isEscaped() || player.isCaptured()) throw new IllegalStateException("Player cannot hold laser button right now.");

        double buttonCenterX = MAP_2_LASER_BUTTON.x() + (MAP_2_LASER_BUTTON.width() / 2.0);
        double buttonCenterY = MAP_2_LASER_BUTTON.y() + (MAP_2_LASER_BUTTON.height() / 2.0);

        if (calculateDistance(player.getX(), player.getY(), buttonCenterX, buttonCenterY) > LASER_BUTTON_INTERACTION_RANGE) {
            throw new IllegalStateException("Player is too far from the laser button.");
        }

        session.setVaultLaserDisabled(true);
        session.setLaserButtonHeldByPlayerId(player.getPlayerId());
        broadcastGameState(session);
        return session;
    }

    public GameSession releaseLaserButton(String roomCode, LaserButtonRequest request) {
        GameSession session = getSession(roomCode);
        if (request.getPlayerId().equals(session.getLaserButtonHeldByPlayerId())) {
            session.setVaultLaserDisabled(false);
            session.setLaserButtonHeldByPlayerId(null);
        }
        broadcastGameState(session);
        return session;
    }

    public GameSession collectLootItem(String roomCode, CollectLootRequest request) {
        GameSession session = getSession(roomCode);
        if (session.getPhase() != GamePhase.COOP_HEIST) throw new IllegalStateException("Loot items can only be collected during COOP_HEIST phase.");

        PlayerState player = session.getPlayers().get(request.getPlayerId());
        if (player == null) throw new IllegalArgumentException("Player not found in game session.");
        if (!MAP_2.equals(player.getCurrentMap())) throw new IllegalStateException("Loot can only be collected in museum_2.");
        if (player.isCaptured() || player.isStunned()) throw new IllegalStateException("Player cannot collect loot right now.");

        LootItemState lootItem = session.getLootItems().stream()
                .filter(item -> item.getLootItemId().equals(request.getLootItemId()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Loot item not found."));

        if (lootItem.isCollected()) throw new IllegalStateException("Loot item is already collected.");
        if (calculateDistance(player.getX(), player.getY(), lootItem.getX(), lootItem.getY()) > LOOT_COLLECT_RANGE) {
            throw new IllegalStateException("Player is too far from loot.");
        }

        if ("painting_06".equals(lootItem.getLootItemId())) {
            long collectedCount = session.getLootItems().stream().filter(LootItemState::isCollected).count();
            if (collectedCount < 11) {
                throw new IllegalStateException("You must collect all other 11 loot items before taking Mona Zika.");
            }
            session.setMonaZikaCollectorId(player.getPlayerId());
        }

        lootItem.setCollected(true);
        lootItem.setCollectedByPlayerId(player.getPlayerId());

        if (session.areAllLootItemsCollected()) {
            triggerAlarmWithRule(session, "All loot collected. Betrayal begins.");
        } else {
            broadcastGameState(session);
        }

        return session;
    }

    public GameSession startBetrayalCutscene(String roomCode) {
        GameSession session = getSession(roomCode);
        if (session.getPhase() != GamePhase.ALARM_TRIGGERED) throw new IllegalStateException("Betrayal cutscene can only start after story alarm is triggered.");

        session.setPhase(GamePhase.BETRAYAL_CUTSCENE);
        broadcastGameState(session);
        return session;
    }

    public GameSession startBetrayalEscape(String roomCode) {
        GameSession session = getSession(roomCode);
        if (session.getPhase() != GamePhase.BETRAYAL_CUTSCENE) throw new IllegalStateException("Betrayal escape can only start after betrayal cutscene.");

        for (PlayerState player : session.getPlayers().values()) {
            player.setCurrentMap(MAP_2);
            player.setEscaped(false);
            player.setCaptured(false);
            player.setCapturedByGuardId(null);
            player.setStunned(false);
            player.setStunnedUntilEpochMs(0);
            player.setSlowed(false);
            player.setSlowedUntilEpochMs(0);
            player.setAnimationState("IDLE");

            switch (player.getSpawnIndex()) {
                case 1 -> { player.setX(BETRAYAL_PLAYER_SPAWN_1_X); player.setY(BETRAYAL_PLAYER_SPAWN_1_Y); }
                case 2 -> { player.setX(BETRAYAL_PLAYER_SPAWN_2_X); player.setY(BETRAYAL_PLAYER_SPAWN_2_Y); }
                case 3 -> { player.setX(BETRAYAL_PLAYER_SPAWN_3_X); player.setY(BETRAYAL_PLAYER_SPAWN_3_Y); }
                default -> { player.setX(BETRAYAL_PLAYER_SPAWN_1_X); player.setY(BETRAYAL_PLAYER_SPAWN_1_Y); }
            }
        }

        session.setCurrentMap(MAP_2);
        session.setVaultLaserDisabled(false);
        session.setLaserButtonHeldByPlayerId(null);

        setupBetrayalGuards(session);
        assignMonaZikaCarrier(session);

        session.setPhase(GamePhase.BETRAYAL_ESCAPE);
        broadcastGameState(session);

        return session;
    }

    private void assignMonaZikaCarrier(GameSession session) {
        String collectorId = session.getMonaZikaCollectorId();
        PlayerState collector = collectorId != null ? session.getPlayers().get(collectorId) : null;

        for (PlayerState player : session.getPlayers().values()) {
            player.setCarryingLoot(false);
        }

        if (collector != null && !collector.isEscaped() && !collector.isCaptured() && collector.isConnected()) {
            collector.setCarryingLoot(true);
            session.getLoot().setCarrierPlayerId(collector.getPlayerId());
            session.getLoot().setCurrentMap(collector.getCurrentMap());
            session.getLoot().setCarried(true);
            session.getLoot().setX(collector.getX());
            session.getLoot().setY(collector.getY());
        } else {
            assignRandomLootCarrier(session);
        }
    }

    private void setupBetrayalGuards(GameSession session) {
        List<GuardState> guards = new ArrayList<>();
        guards.add(GuardState.builder()
                .guardId("guard_01").currentMap(MAP_2).x(BETRAYAL_GUARD_1_START_X).y(BETRAYAL_GUARD_1_START_Y)
                .targetX(BETRAYAL_PLAYER_SPAWN_1_X).targetY(BETRAYAL_PLAYER_SPAWN_1_Y)
                .patrolIndex(0).state("CHASING").build());
        guards.add(GuardState.builder()
                .guardId("guard_02").currentMap(MAP_2).x(BETRAYAL_GUARD_2_START_X).y(BETRAYAL_GUARD_2_START_Y)
                .targetX(BETRAYAL_PLAYER_SPAWN_2_X).targetY(BETRAYAL_PLAYER_SPAWN_2_Y)
                .patrolIndex(0).state("CHASING").build());

        session.setGuards(guards);
        chaseMemory.remove(session.getRoomCode());
    }

    public GameSession attackPlayer(String roomCode, AttackRequest request) {
        GameSession session = getSession(roomCode);
        if (session.getPhase() != GamePhase.BETRAYAL_ESCAPE) throw new IllegalStateException("Attacking is only allowed during BETRAYAL_ESCAPE phase.");

        PlayerState attacker = session.getPlayers().get(request.getAttackerPlayerId());
        PlayerState target = session.getPlayers().get(request.getTargetPlayerId());

        if (attacker == null || target == null) throw new IllegalArgumentException("Attacker or target player not found.");
        if (!safeEquals(attacker.getCurrentMap(), target.getCurrentMap())) throw new IllegalStateException("Players are not on the same map.");
        if (attacker.getPlayerId().equals(target.getPlayerId())) throw new IllegalStateException("Player cannot attack himself.");
        if (attacker.isStunned() || attacker.isEscaped() || attacker.isCaptured()) throw new IllegalStateException("Attacker cannot attack right now.");
        if (target.isEscaped() || target.isCaptured() || target.isStunned()) throw new IllegalStateException("Target cannot be attacked right now.");
        if (calculateDistance(attacker.getX(), attacker.getY(), target.getX(), target.getY()) > ATTACK_RANGE) throw new IllegalStateException("Target is too far to attack.");

        makePlayerFall(session, target, BANANA_STUN_DURATION_MS);
        broadcastGameState(session);
        return session;
    }

    public GameSession pickupDroppedLoot(String roomCode, PickupLootRequest request) {
        GameSession session = getSession(roomCode);
        if (session.getPhase() != GamePhase.BETRAYAL_ESCAPE) throw new IllegalStateException("Loot pickup is only allowed during BETRAYAL_ESCAPE phase.");

        PlayerState player = session.getPlayers().get(request.getPlayerId());
        if (player == null) throw new IllegalArgumentException("Player not found.");
        if (player.isStunned() || player.isEscaped() || player.isCaptured()) throw new IllegalStateException("Player cannot pick up loot right now.");
        if (session.getLoot().isCarried()) throw new IllegalStateException("Loot is already being carried.");
        if (!safeEquals(player.getCurrentMap(), session.getLoot().getCurrentMap())) throw new IllegalStateException("Loot is on another map.");
        if (calculateDistance(player.getX(), player.getY(), session.getLoot().getX(), session.getLoot().getY()) > PICKUP_RANGE) throw new IllegalStateException("Player is too far from dropped loot.");

        for (PlayerState currentPlayer : session.getPlayers().values()) {
            currentPlayer.setCarryingLoot(false);
        }

        player.setCarryingLoot(true);
        session.getLoot().setCarrierPlayerId(player.getPlayerId());
        session.getLoot().setCurrentMap(player.getCurrentMap());
        session.getLoot().setCarried(true);
        session.getLoot().setX(player.getX());
        session.getLoot().setY(player.getY());

        broadcastGameState(session);
        return session;
    }

    public GameSession dropTrap(String roomCode, DropTrapRequest request) {
        GameSession session = getSession(roomCode);
        if (session.getPhase() != GamePhase.BETRAYAL_ESCAPE) throw new IllegalStateException("Traps can only be dropped during BETRAYAL_ESCAPE.");

        PlayerState player = session.getPlayers().get(request.getPlayerId());
        if (player == null) throw new IllegalArgumentException("Player not found.");
        if (player.isStunned() || player.isEscaped() || player.isCaptured()) throw new IllegalStateException("Player cannot drop trap right now.");

        long now = System.currentTimeMillis();
        if (player.getTrapCooldownUntilEpochMs() > now) throw new IllegalStateException("Trap is on cooldown.");

        String type = request.getType() == null || request.getType().isBlank() ? "BANANA" : request.getType();
        if (!"BANANA".equalsIgnoreCase(type)) throw new IllegalArgumentException("Only BANANA trap is supported.");

        TrapState trap = TrapState.builder()
                .trapId("trap_" + UUID.randomUUID())
                .type("BANANA")
                .ownerPlayerId(player.getPlayerId())
                .currentMap(player.getCurrentMap())
                .x(player.getX())
                .y(player.getY())
                .active(true)
                .build();

        if (session.getTraps() == null) session.setTraps(new ArrayList<>());

        session.getTraps().add(trap);
        player.setTrapCooldownUntilEpochMs(now + TRAP_DROP_COOLDOWN_MS);

        broadcastGameState(session);
        return session;
    }

    public GameSession unstunPlayer(String roomCode, String playerId) {
        GameSession session = getSession(roomCode);
        PlayerState player = session.getPlayers().get(playerId);
        if (player == null) throw new IllegalArgumentException("Player not found.");

        player.setStunned(false);
        player.setStunnedUntilEpochMs(0);
        player.setAnimationState("IDLE");

        broadcastGameState(session);
        return session;
    }

    public void broadcastGameState(GameSession session) {
        GameStateMessage message = GameStateMessage.builder()
                .type("GAME_STATE")
                .roomCode(session.getRoomCode())
                .phase(session.getPhase())
                .currentMap(session.getCurrentMap())
                .players(new ArrayList<>(session.getPlayers().values()))
                .museum1Guards(session.getMuseum1Guards())
                .guards(session.getGuards())
                .lootItems(session.getLootItems())
                .loot(session.getLoot())
                .traps(session.getTraps())
                .winnerPlayerId(session.getWinnerPlayerId())
                .guardDistracted(session.isGuardDistracted())
                .guardDistractedByPlayerId(session.getGuardDistractedByPlayerId())
                .vaultLaserDisabled(session.isVaultLaserDisabled())
                .laserButtonHeldByPlayerId(session.getLaserButtonHeldByPlayerId())
                .failureReason(session.getFailureReason())
                .timestamp(Instant.now()) // <-- Removed .toString() here
                .build();

        messagingTemplate.convertAndSend("/topic/game/" + session.getRoomCode(), message);
    }

    private void updateAllPlayerTimedStatuses(GameSession session) {
        if (session.getPlayers() == null) return;
        for (PlayerState player : session.getPlayers().values()) {
            updatePlayerTimedStatus(player);
        }
    }

    private void updatePlayerTimedStatus(PlayerState player) {
        if (player == null) return;
        long now = System.currentTimeMillis();

        if (player.isStunned() && player.getStunnedUntilEpochMs() > 0 && player.getStunnedUntilEpochMs() <= now) {
            player.setStunned(false);
            player.setStunnedUntilEpochMs(0);
            player.setAnimationState("IDLE");
        }

        if (player.isSlowed() && player.getSlowedUntilEpochMs() > 0 && player.getSlowedUntilEpochMs() <= now) {
            player.setSlowed(false);
            player.setSlowedUntilEpochMs(0);
        }
    }

    private void makePlayerFall(GameSession session, PlayerState player, long durationMs) {
        if (player == null) return;
        if (player.isCarryingLoot()) dropLootFromCarrier(session, player);

        long now = System.currentTimeMillis();
        player.setStunned(true);
        player.setStunnedUntilEpochMs(now + durationMs);
        player.setAnimationState("STUNNED");
    }

    private void capturePlayer(GameSession session, PlayerState player, GuardState guard) {
        if (player == null) return;
        if (player.isCarryingLoot()) dropLootFromCarrier(session, player);

        player.setCaptured(true);
        player.setCapturedByGuardId(guard == null ? null : guard.getGuardId());
        player.setStunned(false);
        player.setStunnedUntilEpochMs(0);
        player.setSlowed(false);
        player.setSlowedUntilEpochMs(0);
        player.setCarryingLoot(false);
        player.setAnimationState("CAPTURED");

        checkAllPlayersCapturedOrEscaped(session);
    }

    private void capturePlayerFromMuseum1Guard(GameSession session, PlayerState player, Museum1GuardState guard) {
        if (player == null) return;
        if (player.isCarryingLoot()) dropLootFromCarrier(session, player);

        player.setCaptured(true);
        player.setCapturedByGuardId(guard == null ? null : guard.getGuardId());
        player.setStunned(false);
        player.setStunnedUntilEpochMs(0);
        player.setSlowed(false);
        player.setSlowedUntilEpochMs(0);
        player.setCarryingLoot(false);
        player.setAnimationState("CAPTURED");

        checkAllPlayersCapturedOrEscaped(session);
    }

    private void checkAllPlayersCapturedOrEscaped(GameSession session) {
        boolean everyoneCapturedOrEscaped = session.getPlayers().values().stream()
                .allMatch(player -> player.isCaptured() || player.isEscaped());

        if (everyoneCapturedOrEscaped) {
            session.setPhase(GamePhase.GAME_OVER);
            session.setWinnerPlayerId(null);
            session.setFailureReason("All thieves were captured.");
            session.setEndedAt(Instant.now());
        }
    }

    private List<Museum1GuardState> createMuseum1Guards() {
        List<Museum1GuardState> guards = new ArrayList<>();
        guards.add(createMuseum1Guard("museum1_guard_01", 505.333, 320));
        guards.add(createMuseum1Guard("museum1_guard_02", 604, 1328));
        guards.add(createMuseum1Guard("museum1_guard_03", 417.333, 1521.33));
        guards.add(createMuseum1Guard("museum1_guard_04", 454.667, 726.667));
        return guards;
    }

    private Museum1GuardState createMuseum1Guard(String guardId, double x, double y) {
        return Museum1GuardState.builder()
                .guardId(guardId)
                .currentMap(MAP_1)
                .x(x)
                .y(y)
                .catchRange(MUSEUM_1_GUARD_FRONT_DEPTH)
                .distractRange(MUSEUM_1_GUARD_DISTRACT_RANGE)
                .state("ACTIVE")
                .distractedByPlayerId(null)
                .build();
    }

    private Museum1GuardState findNearestActiveMuseum1GuardInRange(GameSession session, PlayerState player, double maxRange) {
        if (session.getMuseum1Guards() == null) return null;

        Museum1GuardState nearestGuard = null;
        double nearestDistance = Double.MAX_VALUE;

        for (Museum1GuardState guard : session.getMuseum1Guards()) {
            if (guard == null || !"ACTIVE".equals(guard.getState())) continue;

            double distance = calculateDistance(player.getX(), player.getY(), guard.getX(), guard.getY());
            if (distance <= maxRange && distance < nearestDistance) {
                nearestDistance = distance;
                nearestGuard = guard;
            }
        }
        return nearestGuard;
    }

    private void checkMuseum1GuardCatch(GameSession session) {
        if (session.getPhase() != GamePhase.COOP_HEIST) return;
        if (session.getMuseum1Guards() == null || session.getMuseum1Guards().isEmpty()) return;

        for (Museum1GuardState guard : session.getMuseum1Guards()) {
            if (guard == null || "DISTRACTED".equals(guard.getState()) || "STUNNED".equals(guard.getState()) || !"ACTIVE".equals(guard.getState())) continue;

            int playersSeenInFrontZone = 0;
            for (PlayerState player : session.getPlayers().values()) {
                if (player == null || !MAP_1.equals(player.getCurrentMap()) || player.isEscaped() || player.isStunned() || player.isCaptured()) continue;
                if (isPlayerInMuseum1GuardFrontZone(player, guard)) playersSeenInFrontZone++;
            }

            if (playersSeenInFrontZone >= 2) {
                triggerAlarmWithRule(session, "A guard saw multiple thieves moving in museum_1.");
                return;
            }
        }
    }

    private boolean isPlayerInMuseum1GuardFrontZone(PlayerState player, Museum1GuardState guard) {
        double playerCenterX = player.getX() + (PLAYER_WIDTH / 2.0);
        double playerCenterY = player.getY() + (PLAYER_HEIGHT / 2.0);
        double minX = guard.getX() - MUSEUM_1_GUARD_FRONT_HALF_WIDTH;
        double maxX = guard.getX() + MUSEUM_1_GUARD_FRONT_HALF_WIDTH;
        double minY = guard.getY() - MUSEUM_1_GUARD_FRONT_DEPTH;
        double maxY = guard.getY() - MUSEUM_1_GUARD_SAFE_APPROACH_MARGIN;

        return playerCenterX >= minX && playerCenterX <= maxX && playerCenterY >= minY && playerCenterY <= maxY;
    }

    private void updateMuseum1GuardsChasingPlayers(GameSession session) {
        if (session.getMuseum1Guards() == null || session.getMuseum1Guards().isEmpty()) return;
        if (session.getPhase() != GamePhase.BETRAYAL_ESCAPE) return;

        for (Museum1GuardState guard : session.getMuseum1Guards()) {
            if (guard == null || "STUNNED".equals(guard.getState())) continue;

            PlayerState target = findNearestBetrayalTargetForMuseum1Guard(session, guard);
            if (target == null) {
                guard.setState("SEARCHING");
                continue;
            }

            guard.setState("CHASING");
            guard.setDistractedByPlayerId(null);
            moveMuseum1GuardTowardsPlayer(guard, target);
        }
    }

    private PlayerState findNearestBetrayalTargetForMuseum1Guard(GameSession session, Museum1GuardState guard) {
        PlayerState nearestPlayer = null;
        double nearestDistance = Double.MAX_VALUE;

        for (PlayerState player : session.getPlayers().values()) {
            if (player == null || !MAP_1.equals(player.getCurrentMap()) || player.isEscaped() || player.isCaptured() || player.isStunned()) continue;
            double distance = calculateDistance(guard.getX(), guard.getY(), player.getX(), player.getY());
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestPlayer = player;
            }
        }
        return nearestPlayer;
    }

    private void moveMuseum1GuardTowardsPlayer(Museum1GuardState guard, PlayerState target) {
        double dx = target.getX() - guard.getX();
        double dy = target.getY() - guard.getY();
        double distance = Math.sqrt((dx * dx) + (dy * dy));

        if (distance <= 0.001) return;

        double moveX = (dx / distance) * MUSEUM_1_BETRAYAL_GUARD_CHASE_SPEED;
        double moveY = (dy / distance) * MUSEUM_1_BETRAYAL_GUARD_CHASE_SPEED;

        double currentX = guard.getX();
        double currentY = guard.getY();

        boolean movedX = false;
        if (canGuardMoveToMap1(currentX + moveX, currentY)) {
            guard.setX(currentX + moveX);
            movedX = true;
        }

        if (canGuardMoveToMap1(movedX ? guard.getX() : currentX, currentY + moveY)) {
            guard.setY(currentY + moveY);
        }
    }

    private boolean canGuardMoveToMap1(double newX, double newY) {
        if (newX < 0 || newY < 0 || newX + GUARD_WIDTH > MAP_1_WIDTH || newY + GUARD_HEIGHT > MAP_1_HEIGHT) return false;
        for (CollisionRect wall : MUSEUM_1_COLLISION_RECTS) {
            if (isColliding(newX, newY, GUARD_WIDTH, GUARD_HEIGHT, wall.x(), wall.y(), wall.width(), wall.height())) return false;
        }
        return true;
    }

    private void checkMuseum1BetrayalGuardCatch(GameSession session) {
        if (session.getMuseum1Guards() == null || session.getMuseum1Guards().isEmpty() || session.getPhase() != GamePhase.BETRAYAL_ESCAPE) return;

        for (Museum1GuardState guard : session.getMuseum1Guards()) {
            if (guard == null || "STUNNED".equals(guard.getState())) continue;

            for (PlayerState player : session.getPlayers().values()) {
                if (player == null || !MAP_1.equals(player.getCurrentMap()) || player.isEscaped() || player.isCaptured() || player.isStunned()) continue;
                if (calculateDistance(guard.getX(), guard.getY(), player.getX(), player.getY()) <= MUSEUM_1_BETRAYAL_GUARD_CATCH_RANGE) {
                    capturePlayerFromMuseum1Guard(session, player, guard);
                    return;
                }
            }
        }
    }

    private void applyMapTransitionRules(GameSession session, PlayerState player) {
        if (session.getPhase() == GamePhase.COOP_HEIST && MAP_1.equals(player.getCurrentMap()) && isTouchingEnter2Door(player)) {
            moveAllPlayersToMuseum2(session);
            return;
        }

        if (session.getPhase() == GamePhase.BETRAYAL_ESCAPE) {
            if (MAP_2.equals(player.getCurrentMap()) && isPlayerTouching(player, MAP_2_RETURN_TO_MAP_1_DOOR)) {
                moveSinglePlayerToMuseum1UpperDoor(player);
                return;
            }

            if (MAP_1.equals(player.getCurrentMap()) && player.isCarryingLoot() && isPlayerTouching(player, MAP_1_FINAL_EXIT_DOOR)) {
                finishGameWithWinner(session, player);
            }
        }
    }

    private boolean isTouchingEnter2Door(PlayerState player) {
        return isColliding(player.getX(), player.getY(), PLAYER_WIDTH, PLAYER_HEIGHT, MAP_1_ENTER_2_DOOR.x(), MAP_1_ENTER_2_DOOR.y(), MAP_1_ENTER_2_DOOR.width(), MAP_1_ENTER_2_DOOR.height());
    }

    private void moveAllPlayersToMuseum2(GameSession session) {
        releaseAllMuseum1Guards(session);
        session.setCurrentMap(MAP_2);
        session.setVaultLaserDisabled(false);
        session.setLaserButtonHeldByPlayerId(null);

        for (PlayerState player : session.getPlayers().values()) {
            player.setCurrentMap(MAP_2);
            player.setX(getMuseum2SpawnX(player.getSpawnIndex()));
            player.setY(getMuseum2SpawnY(player.getSpawnIndex()));
            player.setAnimationState("IDLE");
        }
        setupMuseum2Guards(session);
    }

    private void releaseAllMuseum1Guards(GameSession session) {
        if (session.getMuseum1Guards() != null) {
            for (Museum1GuardState guard : session.getMuseum1Guards()) {
                if (guard != null && "DISTRACTED".equals(guard.getState())) {
                    guard.setState("ACTIVE");
                    guard.setDistractedByPlayerId(null);
                }
            }
        }
        session.setGuardDistracted(false);
        session.setGuardDistractedByPlayerId(null);
        session.setGuardDistractedAt(null);
    }

    private void moveSinglePlayerToMuseum1UpperDoor(PlayerState player) {
        player.setCurrentMap(MAP_1);
        player.setX(getMuseum1UpperDoorSpawnX(player.getSpawnIndex()));
        player.setY(getMuseum1UpperDoorSpawnY(player.getSpawnIndex()));
        player.setAnimationState("IDLE");
    }

    private void finishGameWithWinner(GameSession session, PlayerState winner) {
        session.setPhase(GamePhase.GAME_OVER);
        session.setWinnerPlayerId(winner.getPlayerId());
        session.setEndedAt(Instant.now());

        // Tells the losers exactly who betrayed them
        session.setFailureReason(winner.getPlayerName() + " has escaped! You've been left behind!");

        for (PlayerState player : session.getPlayers().values()) {
            player.setEscaped(player.getPlayerId().equals(winner.getPlayerId()));
        }
    }
    private void applyLaserDangerRules(GameSession session, PlayerState player) {
        if (session.getPhase() != GamePhase.COOP_HEIST || !MAP_2.equals(player.getCurrentMap()) || session.isVaultLaserDisabled()) return;

        for (CollisionRect laser : MAP_2_LASER_RECTS) {
            if (isPlayerTouching(player, laser)) {
                triggerAlarmWithRule(session, "A player touched an active laser before the loot was collected.");
                return;
            }
        }
    }

    private void triggerAlarmWithRule(GameSession session, String reason) {
        if (session.areAllLootItemsCollected()) {
            session.setPhase(GamePhase.ALARM_TRIGGERED);
            session.setAlarmTriggeredAt(Instant.now());
            session.setFailureReason(null);
        } else {
            session.setPhase(GamePhase.GAME_OVER);
            session.setEndedAt(Instant.now());
            session.setWinnerPlayerId(null);
            session.setFailureReason(reason);
        }
    }

    private void setupMuseum2Guards(GameSession session) {
        List<GuardState> guards = new ArrayList<>();
        PatrolPoint g1S = MUSEUM_2_GUARD_1_PATROL.get(0);
        PatrolPoint g1N = MUSEUM_2_GUARD_1_PATROL.get(1);
        guards.add(GuardState.builder().guardId("guard_01").currentMap(MAP_2).x(g1S.x()).y(g1S.y()).targetX(g1N.x()).targetY(g1N.y()).patrolIndex(1).state("PATROLLING").build());

        PatrolPoint g2S = MUSEUM_2_GUARD_2_PATROL.get(0);
        PatrolPoint g2N = MUSEUM_2_GUARD_2_PATROL.get(1);
        guards.add(GuardState.builder().guardId("guard_02").currentMap(MAP_2).x(g2S.x()).y(g2S.y()).targetX(g2N.x()).targetY(g2N.y()).patrolIndex(1).state("PATROLLING").build());

        session.setGuards(guards);
    }

    private void updateMuseum2Guards(GameSession session) {
        if (session.getGuards() == null || session.getGuards().isEmpty() || session.getPhase() == GamePhase.GAME_OVER) return;

        if (session.getPhase() == GamePhase.BETRAYAL_ESCAPE) {
            updateMuseum2GuardsChasingPlayers(session);
            return;
        }

        for (GuardState guard : session.getGuards()) {
            if ("STUNNED".equals(guard.getState())) continue;

            List<PatrolPoint> patrol = getPatrolForGuard(guard);
            if (patrol.isEmpty()) continue;

            moveGuardTowardsTarget(guard);

            if (calculateDistance(guard.getX(), guard.getY(), guard.getTargetX(), guard.getTargetY()) <= 2.0) {
                int nextIndex = (guard.getPatrolIndex() + 1) % patrol.size();
                PatrolPoint nextPoint = patrol.get(nextIndex);
                guard.setPatrolIndex(nextIndex);
                guard.setTargetX(nextPoint.x());
                guard.setTargetY(nextPoint.y());
            }
        }
    }

    private void updateMuseum2GuardsChasingPlayers(GameSession session) {
        for (GuardState guard : session.getGuards()) {
            if (guard == null || !MAP_2.equals(guard.getCurrentMap()) || "STUNNED".equals(guard.getState())) continue;

            PlayerState target = findNearestBetrayalTargetForGuard(session, guard);
            if (target == null) {
                guard.setState("SEARCHING");
                continue;
            }

            guard.setState("CHASING");
            guard.setTargetX(target.getX());
            guard.setTargetY(target.getY());
            moveGuardWithPathfinding(session, guard, target);
        }
    }

    private PlayerState findNearestBetrayalTargetForGuard(GameSession session, GuardState guard) {
        PlayerState nearestPlayer = null;
        double nearestDistance = Double.MAX_VALUE;

        for (PlayerState player : session.getPlayers().values()) {
            if (player == null || !MAP_2.equals(player.getCurrentMap()) || player.isEscaped() || player.isCaptured() || player.isStunned()) continue;
            double distance = calculateDistance(guard.getX(), guard.getY(), player.getX(), player.getY());
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestPlayer = player;
            }
        }
        return nearestPlayer;
    }

    private void moveGuardWithPathfinding(GameSession session, GuardState guard, PlayerState target) {
        Map<String, ChasePathState> sessionMemory = chaseMemory.computeIfAbsent(session.getRoomCode(), key -> new ConcurrentHashMap<>());
        ChasePathState memory = sessionMemory.computeIfAbsent(guard.getGuardId(), key -> new ChasePathState());

        GridCell guardCell = toGridCell(guard.getX(), guard.getY());
        GridCell targetCell = toGridCell(target.getX(), target.getY());
        long now = System.currentTimeMillis();

        boolean shouldRecalculate = memory.path.isEmpty() || memory.targetCell == null || !memory.targetCell.equals(targetCell)
                || !target.getPlayerId().equals(memory.targetPlayerId) || now - memory.lastCalculatedAt >= CHASE_PATH_RECALC_INTERVAL_MS || memory.pathIndex >= memory.path.size();

        if (shouldRecalculate) {
            List<GridCell> newPath = findPathAStar(guardCell, targetCell);
            memory.path = newPath;
            memory.pathIndex = newPath.isEmpty() ? 0 : 1;
            memory.targetCell = targetCell;
            memory.targetPlayerId = target.getPlayerId();
            memory.lastCalculatedAt = now;
        }

        if (memory.path == null || memory.path.isEmpty()) {
            moveGuardTowardsPoint(guard, target.getX(), target.getY(), BETRAYAL_GUARD_CHASE_SPEED);
            return;
        }

        if (memory.pathIndex >= memory.path.size()) return;

        GridCell nextCell = memory.path.get(memory.pathIndex);
        double nextX = gridToWorldX(nextCell);
        double nextY = gridToWorldY(nextCell);

        moveGuardTowardsPoint(guard, nextX, nextY, BETRAYAL_GUARD_CHASE_SPEED);
        if (calculateDistance(guard.getX(), guard.getY(), nextX, nextY) <= BETRAYAL_GUARD_CHASE_SPEED + 2.0) {
            memory.pathIndex++;
        }
    }

    private GridCell toGridCell(double x, double y) {
        return new GridCell((int) Math.floor(x / CHASE_GRID_SIZE), (int) Math.floor(y / CHASE_GRID_SIZE));
    }
    private double gridToWorldX(GridCell cell) { return (cell.col() * CHASE_GRID_SIZE) + (CHASE_GRID_SIZE / 2.0) - (GUARD_WIDTH / 2.0); }
    private double gridToWorldY(GridCell cell) { return (cell.row() * CHASE_GRID_SIZE) + (CHASE_GRID_SIZE / 2.0) - (GUARD_HEIGHT / 2.0); }

    private List<GridCell> findPathAStar(GridCell start, GridCell goal) {
        if (!isGridCellWalkable(start) || !isGridCellWalkable(goal)) return List.of();

        Map<GridCell, GridCell> cameFrom = new ConcurrentHashMap<>();
        Map<GridCell, Double> gScore = new ConcurrentHashMap<>();
        Map<GridCell, Double> fScore = new ConcurrentHashMap<>();
        PriorityQueue<GridCell> openSet = new PriorityQueue<>(Comparator.comparingDouble(cell -> fScore.getOrDefault(cell, Double.MAX_VALUE)));

        gScore.put(start, 0.0);
        fScore.put(start, heuristic(start, goal));
        openSet.add(start);

        int steps = 0;
        while (!openSet.isEmpty() && steps < 2500) {
            steps++;
            GridCell current = openSet.poll();
            if (current.equals(goal)) return reconstructPath(cameFrom, current);

            for (GridCell neighbor : getWalkableNeighbors(current)) {
                double tentativeG = gScore.getOrDefault(current, Double.MAX_VALUE) + movementCost(current, neighbor);
                if (tentativeG < gScore.getOrDefault(neighbor, Double.MAX_VALUE)) {
                    cameFrom.put(neighbor, current);
                    gScore.put(neighbor, tentativeG);
                    fScore.put(neighbor, tentativeG + heuristic(neighbor, goal));
                    if (!openSet.contains(neighbor)) openSet.add(neighbor);
                }
            }
        }
        return List.of();
    }

    private List<GridCell> reconstructPath(Map<GridCell, GridCell> cameFrom, GridCell current) {
        List<GridCell> path = new ArrayList<>();
        path.add(current);
        while (cameFrom.containsKey(current)) {
            current = cameFrom.get(current);
            path.add(0, current);
        }
        return path;
    }

    private double heuristic(GridCell first, GridCell second) { return Math.abs(first.col() - second.col()) + Math.abs(first.row() - second.row()); }
    private double movementCost(GridCell from, GridCell to) { return (from.col() != to.col() && from.row() != to.row()) ? 1.4 : 1.0; }

    private List<GridCell> getWalkableNeighbors(GridCell cell) {
        List<GridCell> neighbors = new ArrayList<>();
        for (int dc = -1; dc <= 1; dc++) {
            for (int dr = -1; dr <= 1; dr++) {
                if (dc == 0 && dr == 0) continue;
                GridCell neighbor = new GridCell(cell.col() + dc, cell.row() + dr);
                if (!isGridCellWalkable(neighbor)) continue;
                if (dc != 0 && dr != 0) {
                    if (!isGridCellWalkable(new GridCell(cell.col() + dc, cell.row())) || !isGridCellWalkable(new GridCell(cell.col(), cell.row() + dr))) continue;
                }
                neighbors.add(neighbor);
            }
        }
        return neighbors;
    }

    private boolean isGridCellWalkable(GridCell cell) { return canGuardMoveTo(MAP_2, gridToWorldX(cell), gridToWorldY(cell)); }

    private List<PatrolPoint> getPatrolForGuard(GuardState guard) {
        return "guard_02".equals(guard.getGuardId()) ? MUSEUM_2_GUARD_2_PATROL : MUSEUM_2_GUARD_1_PATROL;
    }

    private void moveGuardTowardsTarget(GuardState guard) {
        double dx = guard.getTargetX() - guard.getX();
        double dy = guard.getTargetY() - guard.getY();
        double distance = Math.sqrt((dx * dx) + (dy * dy));

        if (distance <= GUARD_PATROL_SPEED) {
            guard.setX(guard.getTargetX());
            guard.setY(guard.getTargetY());
            return;
        }

        double moveX = (dx / distance) * GUARD_PATROL_SPEED;
        double moveY = (dy / distance) * GUARD_PATROL_SPEED;

        boolean moved = false;
        if (canGuardMoveTo(MAP_2, guard.getX() + moveX, guard.getY())) {
            guard.setX(guard.getX() + moveX);
            moved = true;
        }
        if (canGuardMoveTo(MAP_2, guard.getX(), guard.getY() + moveY)) {
            guard.setY(guard.getY() + moveY);
            moved = true;
        }

        if (!moved) {
            List<PatrolPoint> patrol = getPatrolForGuard(guard);
            if (!patrol.isEmpty()) {
                int nextIndex = (guard.getPatrolIndex() + 1) % patrol.size();
                guard.setPatrolIndex(nextIndex);
                guard.setTargetX(patrol.get(nextIndex).x());
                guard.setTargetY(patrol.get(nextIndex).y());
            }
        }
    }

    private void moveGuardTowardsPoint(GuardState guard, double targetX, double targetY, double speed) {
        double dx = targetX - guard.getX();
        double dy = targetY - guard.getY();
        double distance = Math.sqrt((dx * dx) + (dy * dy));

        if (distance <= 0.001) return;
        if (distance <= speed) {
            if (canGuardMoveTo(MAP_2, targetX, targetY)) { guard.setX(targetX); guard.setY(targetY); }
            return;
        }

        double moveX = (dx / distance) * speed;
        double moveY = (dy / distance) * speed;

        boolean movedX = false;
        if (canGuardMoveTo(MAP_2, guard.getX() + moveX, guard.getY())) { guard.setX(guard.getX() + moveX); movedX = true; }
        if (canGuardMoveTo(MAP_2, movedX ? guard.getX() : guard.getX(), guard.getY() + moveY)) { guard.setY(guard.getY() + moveY); }
    }

    private boolean canGuardMoveTo(String mapName, double newX, double newY) {
        if (newX < 0 || newY < 0 || newX + GUARD_WIDTH > getMapWidth(mapName) || newY + GUARD_HEIGHT > getMapHeight(mapName)) return false;
        for (CollisionRect wall : getCollisionRects(mapName)) {
            if (isColliding(newX, newY, GUARD_WIDTH, GUARD_HEIGHT, wall.x(), wall.y(), wall.width(), wall.height())) return false;
        }
        return true;
    }

    private void checkMuseum2GuardCatch(GameSession session) {
        if (session.getGuards() == null || session.getGuards().isEmpty() || session.getPhase() == GamePhase.GAME_OVER) return;

        for (GuardState guard : session.getGuards()) {
            if ("STUNNED".equals(guard.getState())) continue;

            for (PlayerState player : session.getPlayers().values()) {
                if (player == null || player.isEscaped() || player.isCaptured() || player.isStunned() || !safeEquals(guard.getCurrentMap(), player.getCurrentMap())) continue;

                double distance = calculateDistance(guard.getX(), guard.getY(), player.getX(), player.getY());
                if (session.getPhase() == GamePhase.BETRAYAL_ESCAPE) {
                    if (distance <= BETRAYAL_GUARD_CATCH_RANGE) capturePlayer(session, player, guard);
                } else {
                    if (distance <= GUARD_CATCH_RANGE) triggerAlarmWithRule(session, "A guard caught a thief before the loot was collected.");
                }
            }
        }
    }

    private void checkTrapCollisionForPlayer(GameSession session, PlayerState player) {
        if (session.getPhase() != GamePhase.BETRAYAL_ESCAPE || session.getTraps() == null || session.getTraps().isEmpty() || player.isEscaped() || player.isCaptured() || player.isStunned()) return;

        for (TrapState trap : session.getTraps()) {
            if (trap == null || !trap.isActive() || !"BANANA".equalsIgnoreCase(trap.getType()) || player.getPlayerId().equals(trap.getOwnerPlayerId()) || !safeEquals(player.getCurrentMap(), trap.getCurrentMap())) continue;

            if (calculateDistance(player.getX(), player.getY(), trap.getX(), trap.getY()) <= BANANA_TRIGGER_RANGE) {
                trap.setActive(false);
                makePlayerFall(session, player, BANANA_STUN_DURATION_MS);
                return;
            }
        }
    }

    private void checkGuardTrapCollisions(GameSession session) {
        if (session.getPhase() != GamePhase.BETRAYAL_ESCAPE || session.getTraps() == null || session.getTraps().isEmpty()) return;
        long now = System.currentTimeMillis();

        for (TrapState trap : session.getTraps()) {
            if (trap == null || !trap.isActive() || !"BANANA".equalsIgnoreCase(trap.getType())) continue;

            if (session.getGuards() != null) {
                for (GuardState guard : session.getGuards()) {
                    if ("STUNNED".equals(guard.getState()) || !safeEquals(guard.getCurrentMap(), trap.getCurrentMap())) continue;
                    if (calculateDistance(guard.getX(), guard.getY(), trap.getX(), trap.getY()) <= BANANA_TRIGGER_RANGE) {
                        trap.setActive(false);
                        guard.setState("STUNNED");
                        guard.setStunnedUntilEpochMs(now + BANANA_STUN_DURATION_MS);
                        break;
                    }
                }
            }
            if (!trap.isActive()) continue;

            if (session.getMuseum1Guards() != null) {
                for (Museum1GuardState guard : session.getMuseum1Guards()) {
                    if ("STUNNED".equals(guard.getState()) || !safeEquals(guard.getCurrentMap(), trap.getCurrentMap())) continue;
                    if (calculateDistance(guard.getX(), guard.getY(), trap.getX(), trap.getY()) <= BANANA_TRIGGER_RANGE) {
                        trap.setActive(false);
                        guard.setState("STUNNED");
                        guard.setStunnedUntilEpochMs(now + BANANA_STUN_DURATION_MS);
                        break;
                    }
                }
            }
        }
    }

    private void assignRandomLootCarrier(GameSession session) {
        List<PlayerState> activePlayers = session.getPlayers().values().stream().filter(p -> !p.isEscaped() && !p.isCaptured() && p.isConnected()).toList();
        if (activePlayers.isEmpty()) return;

        PlayerState selectedCarrier = activePlayers.get(random.nextInt(activePlayers.size()));
        for (PlayerState player : session.getPlayers().values()) player.setCarryingLoot(false);
        selectedCarrier.setCarryingLoot(true);

        session.getLoot().setCarrierPlayerId(selectedCarrier.getPlayerId());
        session.getLoot().setCurrentMap(selectedCarrier.getCurrentMap());
        session.getLoot().setCarried(true);
        session.getLoot().setX(selectedCarrier.getX());
        session.getLoot().setY(selectedCarrier.getY());
    }

    private void dropLootFromCarrier(GameSession session, PlayerState carrier) {
        carrier.setCarryingLoot(false);
        session.getLoot().setCarrierPlayerId(null);
        session.getLoot().setCurrentMap(carrier.getCurrentMap());
        session.getLoot().setCarried(false);
        session.getLoot().setX(carrier.getX());
        session.getLoot().setY(carrier.getY());
    }

    private boolean isMovementAllowed(GamePhase phase) { return phase == GamePhase.COOP_HEIST || phase == GamePhase.BETRAYAL_ESCAPE; }

    private double getSpeedForPlayer(GameSession session, PlayerState player) {
        double speed = session.getPhase() == GamePhase.BETRAYAL_ESCAPE ? BETRAYAL_ESCAPE_SPEED : PLAYER_SPEED;
        long now = System.currentTimeMillis();
        if (player.getSlowedUntilEpochMs() > now) { player.setSlowed(true); return speed * SLOWED_SPEED_MULTIPLIER; }
        if (player.isSlowed()) { player.setSlowed(false); player.setSlowedUntilEpochMs(0); }
        return speed;
    }

    private String getEffectiveMapForPlayer(GameSession session, PlayerState player) { return (player.getCurrentMap() != null && !player.getCurrentMap().isBlank()) ? player.getCurrentMap() : session.getCurrentMap(); }
    private boolean canMoveTo(String mapName, double newX, double newY) {
        if (newX < 0 || newY < 0 || newX + PLAYER_WIDTH > getMapWidth(mapName) || newY + PLAYER_HEIGHT > getMapHeight(mapName)) return false;
        for (CollisionRect wall : getCollisionRects(mapName)) if (isColliding(newX, newY, PLAYER_WIDTH, PLAYER_HEIGHT, wall.x(), wall.y(), wall.width(), wall.height())) return false;
        return true;
    }

    private double getMapWidth(String mapName) { return MAP_2.equals(mapName) ? MAP_2_WIDTH : MAP_1_WIDTH; }
    private double getMapHeight(String mapName) { return MAP_2.equals(mapName) ? MAP_2_HEIGHT : MAP_1_HEIGHT; }
    private List<CollisionRect> getCollisionRects(String mapName) { return MAP_2.equals(mapName) ? MUSEUM_2_COLLISION_RECTS : MUSEUM_1_COLLISION_RECTS; }
    private boolean isPlayerTouching(PlayerState player, CollisionRect rect) { return isColliding(player.getX(), player.getY(), PLAYER_WIDTH, PLAYER_HEIGHT, rect.x(), rect.y(), rect.width(), rect.height()); }
    private boolean isColliding(double x1, double y1, double w1, double h1, double x2, double y2, double w2, double h2) { return x1 < x2 + w2 && x1 + w1 > x2 && y1 < y2 + h2 && y1 + h1 > y2; }

    private String resolveAnimationState(PlayerInputMessage inputMessage) {
        if (inputMessage.isUp()) return "WALK_UP";
        if (inputMessage.isDown()) return "WALK_DOWN";
        if (inputMessage.isLeft()) return "WALK_LEFT";
        if (inputMessage.isRight()) return "WALK_RIGHT";
        return "IDLE";
    }

    private double calculateDistance(double x1, double y1, double x2, double y2) { return Math.sqrt(((x2 - x1) * (x2 - x1)) + ((y2 - y1) * (y2 - y1))); }
    private boolean safeEquals(String first, String second) { return first == null ? second == null : first.equals(second); }

    private double getMuseum1SpawnX(int spawnIndex) { return switch (spawnIndex) { case 1 -> 416; case 2 -> 480; case 3 -> 544; default -> 416; }; }
    private double getMuseum1SpawnY(int spawnIndex) { return 1952; }
    private double getMuseum2SpawnX(int spawnIndex) { return switch (spawnIndex) { case 1 -> 364; case 2 -> 365.333; case 3 -> 365.333; default -> 364; }; }
    private double getMuseum2SpawnY(int spawnIndex) { return switch (spawnIndex) { case 1 -> 793.333; case 2 -> 886.667; case 3 -> 982.667; default -> 793.333; }; }
    private double getMuseum1UpperDoorSpawnX(int spawnIndex) { return switch (spawnIndex) { case 1 -> 480; case 2 -> 520; case 3 -> 560; default -> 480; }; }
    private double getMuseum1UpperDoorSpawnY(int spawnIndex) { return 120; }
}