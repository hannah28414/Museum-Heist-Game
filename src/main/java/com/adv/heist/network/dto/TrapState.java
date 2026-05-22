package com.adv.heist.network.dto;


import lombok.Data;

@Data
public class TrapState {

    private String trapId;

    private String type;

    private String ownerPlayerId;

    private String currentMap;

    private double x;

    private double y;

    private boolean active;
}