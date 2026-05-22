package com.museumheist.game.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AttackRequest {

    @NotBlank(message = "Attacker player ID is required")
    private String attackerPlayerId;

    @NotBlank(message = "Target player ID is required")
    private String targetPlayerId;
}