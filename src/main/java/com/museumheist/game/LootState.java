package com.museumheist.game;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LootState {

    private String lootId;

    private String carrierPlayerId;

    private String currentMap;

    private double x;

    private double y;

    private boolean carried;
}