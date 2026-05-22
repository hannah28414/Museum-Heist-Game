package com.museumheist.game;

import com.museumheist.room.GamePhase;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameSession {

    private String roomCode;

    private GamePhase phase;

    private String currentMap;

    private Map<String, PlayerState> players;

    private List<Museum1GuardState> museum1Guards;

    private List<GuardState> guards;

    private List<LootItemState> lootItems;

    private LootState loot;

    private List<TrapState> traps;

    private String winnerPlayerId;

    private boolean guardDistracted;

    private String guardDistractedByPlayerId;

    private Instant guardDistractedAt;

    private boolean vaultLaserDisabled;

    private String laserButtonHeldByPlayerId;

    private String failureReason;

    private String monaZikaCollectorId;

    private Instant startedAt;

    private Instant alarmTriggeredAt;

    private Instant endedAt;

    public static GameSession create(String roomCode, GamePhase phase) {
        return GameSession.builder()
                .roomCode(roomCode)
                .phase(phase)
                .currentMap("museum_1.tmx")
                .players(new LinkedHashMap<>())
                .museum1Guards(new ArrayList<>())
                .guards(new ArrayList<>())
                .lootItems(createMuseum2LootItems())
                .loot(createDefaultMainLoot())
                .traps(new ArrayList<>())
                .winnerPlayerId(null)
                .guardDistracted(false)
                .guardDistractedByPlayerId(null)
                .guardDistractedAt(null)
                .vaultLaserDisabled(false)
                .laserButtonHeldByPlayerId(null)
                .failureReason(null)
                .monaZikaCollectorId(null)
                .startedAt(Instant.now())
                .alarmTriggeredAt(null)
                .endedAt(null)
                .build();
    }

    public boolean areAllLootItemsCollected() {
        if (lootItems == null || lootItems.isEmpty()) {
            return false;
        }

        return lootItems.stream().allMatch(LootItemState::isCollected);
    }

    private static LootState createDefaultMainLoot() {
        return LootState.builder()
                .lootId("main_loot")
                .carrierPlayerId(null)
                .currentMap("museum_2.tmx")
                .x(600)
                .y(300)
                .carried(false)
                .build();
    }

    private static List<LootItemState> createMuseum2LootItems() {
        List<LootItemState> items = new ArrayList<>();

        items.add(createLoot("jew_01", "Ocean Sapphire", 171, 1020));
        items.add(createLoot("jew_02", "Empress Pendant", 279, 1017));
        items.add(createLoot("jew_03", "Cursed Amulet", 464, 1016));
        items.add(createLoot("jew_04", "Imperial Diamond", 729, 1020));
        items.add(createLoot("jew_05", "Ocean Heart", 970, 1018));
        items.add(createLoot("jew_06", "Labyrinth Sapphire", 1112, 1022));

        items.add(createLoot("painting_01", "The Great Wave", 173, 256));
        items.add(createLoot("painting_02", "Coastal Horizon", 372, 254));
        items.add(createLoot("painting_03", "The Starry Night", 590, 252));
        items.add(createLoot("painting_04", "Serene Valley", 358, 705));
        items.add(createLoot("painting_05", "The Royal Crown", 781, 702));
        items.add(createLoot("painting_06", "Mona Zika", 1004, 192));

        return items;
    }

    private static LootItemState createLoot(String lootItemId, String name, double x, double y) {
        return LootItemState.builder()
                .lootItemId(lootItemId)
                .name(name)
                .x(x)
                .y(y)
                .collected(false)
                .collectedByPlayerId(null)
                .build();
    }
}