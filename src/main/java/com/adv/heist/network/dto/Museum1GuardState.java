package com.adv.heist.network.dto;

import lombok.Data;

@Data
public class Museum1GuardState {

    private String guardId;

    private String currentMap;

    private double x;

    private double y;

    private double catchRange;

    private double distractRange;

    private String state;

    private String distractedByPlayerId;

    private long stunnedUntilEpochMs;
}