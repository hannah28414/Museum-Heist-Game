package com.museumheist.game;

import com.museumheist.game.dto.AttackRequest;
import com.museumheist.game.dto.CollectLootRequest;
import com.museumheist.game.dto.DropTrapRequest;
import com.museumheist.game.dto.GuardDistractRequest;
import com.museumheist.game.dto.LaserButtonRequest;
import com.museumheist.game.dto.PickupLootRequest;
import com.museumheist.room.GamePhase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class GameController {

    private final GameSessionService gameSessionService;

    @GetMapping("/{roomCode}")
    public GameSession getGameSession(@PathVariable String roomCode) {
        return gameSessionService.getSession(roomCode);
    }

    @PostMapping("/{roomCode}/phase/{phase}")
    public GameSession changePhase(
            @PathVariable String roomCode,
            @PathVariable GamePhase phase
    ) {
        return gameSessionService.changePhase(roomCode, phase);
    }

    @PostMapping("/{roomCode}/guard/distract")
    public GameSession distractGuard(
            @PathVariable String roomCode,
            @Valid @RequestBody GuardDistractRequest request
    ) {
        return gameSessionService.distractGuard(roomCode, request);
    }

    @PostMapping("/{roomCode}/guard/release")
    public GameSession releaseGuard(
            @PathVariable String roomCode,
            @Valid @RequestBody GuardDistractRequest request
    ) {
        return gameSessionService.releaseGuard(roomCode, request);
    }

    @PostMapping("/{roomCode}/laser-button/hold")
    public GameSession holdLaserButton(
            @PathVariable String roomCode,
            @Valid @RequestBody LaserButtonRequest request
    ) {
        return gameSessionService.holdLaserButton(roomCode, request);
    }

    @PostMapping("/{roomCode}/laser-button/release")
    public GameSession releaseLaserButton(
            @PathVariable String roomCode,
            @Valid @RequestBody LaserButtonRequest request
    ) {
        return gameSessionService.releaseLaserButton(roomCode, request);
    }

    @PostMapping("/{roomCode}/loot/collect")
    public GameSession collectLootItem(
            @PathVariable String roomCode,
            @Valid @RequestBody CollectLootRequest request
    ) {
        return gameSessionService.collectLootItem(roomCode, request);
    }

    @PostMapping("/{roomCode}/betrayal-cutscene")
    public GameSession startBetrayalCutscene(@PathVariable String roomCode) {
        return gameSessionService.startBetrayalCutscene(roomCode);
    }

    @PostMapping("/{roomCode}/betrayal-escape")
    public GameSession startBetrayalEscape(@PathVariable String roomCode) {
        return gameSessionService.startBetrayalEscape(roomCode);
    }

    @PostMapping("/{roomCode}/attack")
    public GameSession attackPlayer(
            @PathVariable String roomCode,
            @Valid @RequestBody AttackRequest request
    ) {
        return gameSessionService.attackPlayer(roomCode, request);
    }

    @PostMapping("/{roomCode}/loot/pickup")
    public GameSession pickupDroppedLoot(
            @PathVariable String roomCode,
            @Valid @RequestBody PickupLootRequest request
    ) {
        return gameSessionService.pickupDroppedLoot(roomCode, request);
    }

    @PostMapping("/{roomCode}/trap/drop")
    public GameSession dropTrap(
            @PathVariable String roomCode,
            @Valid @RequestBody DropTrapRequest request
    ) {
        return gameSessionService.dropTrap(roomCode, request);
    }

    @PostMapping("/{roomCode}/players/{playerId}/unstun")
    public GameSession unstunPlayer(
            @PathVariable String roomCode,
            @PathVariable String playerId
    ) {
        return gameSessionService.unstunPlayer(roomCode, playerId);
    }
}