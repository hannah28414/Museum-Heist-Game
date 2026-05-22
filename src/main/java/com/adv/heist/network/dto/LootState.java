package com.adv.heist.network.dto;

import lombok.Data;

@Data
public class LootState {

    private String lootId;

    private String carrierPlayerId;
    private String currentMap;
    private double x;

    private double y;

    private boolean carried;
}