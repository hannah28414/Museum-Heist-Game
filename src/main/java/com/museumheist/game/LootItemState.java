package com.museumheist.game;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LootItemState {

    private String lootItemId;

    private String name;

    private double x;

    private double y;

    private boolean collected;

    private String collectedByPlayerId;
}