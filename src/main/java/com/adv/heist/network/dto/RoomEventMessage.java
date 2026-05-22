package com.adv.heist.network.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RoomEventMessage {
    private RoomEventType type;
    private String roomCode;
    private String message;
    private JsonNode room; // ADDED: Captures the lobby dashboard data from the backend

    public RoomEventType getType() { return type; }
    public void setType(RoomEventType type) { this.type = type; }

    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public JsonNode getRoom() { return room; }
    public void setRoom(JsonNode room) { this.room = room; }
}