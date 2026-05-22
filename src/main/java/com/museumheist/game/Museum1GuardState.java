package com.museumheist.game;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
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