package com.museumheist.game;

import com.museumheist.game.dto.PlayerInputMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class GameWebSocketController {

    private final GameSessionService gameSessionService;

    @MessageMapping("/game/input")
    public void handlePlayerInput(PlayerInputMessage inputMessage) {
        gameSessionService.handlePlayerInput(inputMessage);
    }
}