package com.museumheist.game.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DropTrapRequest {

    @NotBlank(message = "Player ID is required")
    private String playerId;

    @NotBlank(message = "Trap type is required")
    private String type;
}