package com.museumheist.room.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReadyRequest {

    @NotBlank(message = "Player ID is required")
    private String playerId;

    private boolean ready;
}