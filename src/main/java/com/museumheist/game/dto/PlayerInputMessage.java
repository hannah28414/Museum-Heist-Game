package com.museumheist.game.dto;

import lombok.Data;

@Data
public class PlayerInputMessage {

    private String roomCode;

    private String playerId;

    private boolean up;

    private boolean down;

    private boolean left;

    private boolean right;
}