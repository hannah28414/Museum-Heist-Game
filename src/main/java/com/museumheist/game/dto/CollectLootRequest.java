package com.museumheist.game.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CollectLootRequest {

    @NotBlank(message = "Player ID is required")
    private String playerId;

    @NotBlank(message = "Loot item ID is required")
    private String lootItemId;
}