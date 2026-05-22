package com.museumheist.game.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LaserButtonRequest {

    @NotBlank(message = "Player ID is required")
    private String playerId;
}