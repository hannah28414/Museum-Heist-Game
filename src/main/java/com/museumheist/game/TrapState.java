package com.museumheist.game;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrapState {

    private String trapId;

    private String type;

    private String ownerPlayerId;

    private String currentMap;

    private double x;

    private double y;

    private boolean active;
}