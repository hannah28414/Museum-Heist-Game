package com.museumheist.room.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class JoinRoomRequest {

    @NotBlank(message = "Player name is required")
    private String playerName;

    @NotBlank(message = "Character ID is required")
    private String characterId;
}