package com.adv.heist.network.dto;

import lombok.Data;

@Data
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