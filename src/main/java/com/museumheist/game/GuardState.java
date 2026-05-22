package com.museumheist.game;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GuardState {

    private String guardId;

    private String currentMap;

    private double x;

    private double y;

    private double targetX;

    private double targetY;

    private int patrolIndex;

    private String state;

    private long stunnedUntilEpochMs;
}