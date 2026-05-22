package com.adv.heist.network.dto;

import lombok.Data;

@Data
public class LootItemState {

    private String lootItemId;

    private String name;

    private double x;

    private double y;

    private boolean collected;

    private String collectedByPlayerId;
}