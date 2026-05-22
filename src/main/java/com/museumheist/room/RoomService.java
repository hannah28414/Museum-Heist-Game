package com.museumheist.room;

import com.museumheist.room.dto.CreateRoomRequest;
import com.museumheist.room.dto.CreateRoomResponse;
import com.museumheist.room.dto.JoinRoomRequest;
import com.museumheist.room.dto.JoinRoomResponse;
import com.museumheist.room.dto.RoomResponse;
import com.museumheist.websocket.dto.RoomEventMessage;
import com.museumheist.websocket.dto.RoomEventType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.museumheist.game.GameSessionService;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final SimpMessagingTemplate messagingTemplate;

    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();
    private final GameSessionService gameSessionService;

    @Value("${server.port:8080}")
    private int serverPort;

    public CreateRoomResponse createRoom(CreateRoomRequest request) {
        String roomCode = generateRoomCode();
        String hostPlayerId = generatePlayerId();

        RoomPlayer hostPlayer = RoomPlayer.builder()
                .playerId(hostPlayerId)
                .playerName(request.getPlayerName())
                .characterId(request.getCharacterId())
                .host(true)
                .ready(false)
                .connected(true)
                .spawnIndex(1)
                .joinedAt(Instant.now())
                .build();

        GameRoom room = GameRoom.create(roomCode, hostPlayerId, hostPlayer);
        rooms.put(roomCode, room);

        RoomResponse roomResponse = toRoomResponse(room);

        broadcastRoomEvent(
                roomCode,
                RoomEventType.ROOM_CREATED,
                "Room created.",
                roomResponse
        );

        return CreateRoomResponse.builder()
                .roomCode(roomCode)
                .hostPlayerId(hostPlayerId)
                .hostIp(resolveHostIp())
                .port(serverPort)
                .maxPlayers(room.getMaxPlayers())
                .status(room.getStatus())
                .phase(room.getPhase())
                .players(new ArrayList<>(room.getPlayers().values()))
                .build();
    }

    public JoinRoomResponse joinRoom(String roomCode, JoinRoomRequest request) {
        GameRoom room = getRoomOrThrow(roomCode);

        if (room.getStatus() != RoomStatus.WAITING) {
            throw new IllegalStateException("Room already started.");
        }

        if (room.isFull()) {
            throw new IllegalStateException("Room is full.");
        }

        String playerId = generatePlayerId();
        int spawnIndex = room.getPlayerCount() + 1;

        RoomPlayer player = RoomPlayer.builder()
                .playerId(playerId)
                .playerName(request.getPlayerName())
                .characterId(request.getCharacterId())
                .host(false)
                .ready(false)
                .connected(true)
                .spawnIndex(spawnIndex)
                .joinedAt(Instant.now())
                .build();

        room.getPlayers().put(playerId, player);

        RoomResponse roomResponse = toRoomResponse(room);

        broadcastRoomEvent(
                roomCode,
                RoomEventType.PLAYER_JOINED,
                request.getPlayerName() + " joined the room.",
                roomResponse
        );

        return JoinRoomResponse.builder()
                .roomCode(room.getRoomCode())
                .playerId(playerId)
                .spawnIndex(spawnIndex)
                .maxPlayers(room.getMaxPlayers())
                .status(room.getStatus())
                .phase(room.getPhase())
                .players(new ArrayList<>(room.getPlayers().values()))
                .build();
    }

    public RoomResponse setReady(String roomCode, String playerId, boolean ready) {
        GameRoom room = getRoomOrThrow(roomCode);

        RoomPlayer player = room.getPlayers().get(playerId);

        if (player == null) {
            throw new IllegalArgumentException("Player not found in this room.");
        }

        if (room.getStatus() != RoomStatus.WAITING) {
            throw new IllegalStateException("Cannot change ready state after the game starts.");
        }

        player.setReady(ready);

        RoomResponse roomResponse = toRoomResponse(room);

        broadcastRoomEvent(
                roomCode,
                RoomEventType.PLAYER_READY_CHANGED,
                player.getPlayerName() + " ready state changed.",
                roomResponse
        );

        return roomResponse;
    }

    public RoomResponse startGame(String roomCode, String hostPlayerId) {
        GameRoom room = getRoomOrThrow(roomCode);

        if (!room.getHostPlayerId().equals(hostPlayerId)) {
            throw new IllegalStateException("Only the host can start the game.");
        }

        if (!room.hasMinimumPlayers()) {
            throw new IllegalStateException("At least 2 players are required to start.");
        }

        if (!room.areAllPlayersReady()) {
            throw new IllegalStateException("All players must be ready before starting.");
        }

        room.setStatus(RoomStatus.IN_GAME);
        room.setPhase(GamePhase.OPENING_CUTSCENE);

        RoomResponse roomResponse = toRoomResponse(room);

        broadcastRoomEvent(
                roomCode,
                RoomEventType.MATCH_STARTED,
                "Match started. Opening cutscene begins.",
                roomResponse
        );

        gameSessionService.createSessionFromRoom(room);

        return roomResponse;
    }

    public RoomResponse getRoom(String roomCode) {
        return toRoomResponse(getRoomOrThrow(roomCode));
    }

    private GameRoom getRoomOrThrow(String roomCode) {
        GameRoom room = rooms.get(roomCode);

        if (room == null) {
            throw new IllegalArgumentException("Room not found.");
        }

        return room;
    }

    private RoomResponse toRoomResponse(GameRoom room) {
        return RoomResponse.builder()
                .roomCode(room.getRoomCode())
                .hostPlayerId(room.getHostPlayerId())
                .playerCount(room.getPlayerCount())
                .maxPlayers(room.getMaxPlayers())
                .status(room.getStatus())
                .phase(room.getPhase())
                .players(new ArrayList<>(room.getPlayers().values()))
                .canStart(room.hasMinimumPlayers() && room.areAllPlayersReady())
                .build();
    }

    private void broadcastRoomEvent(
            String roomCode,
            RoomEventType eventType,
            String message,
            RoomResponse roomResponse
    ) {
        RoomEventMessage eventMessage = RoomEventMessage.builder()
                .type(eventType)
                .roomCode(roomCode)
                .message(message)
                .room(roomResponse)
                .timestamp(Instant.now())
                .build();

        messagingTemplate.convertAndSend(
                "/topic/rooms/" + roomCode,
                eventMessage
        );
    }

    private String generateRoomCode() {
        String code;

        do {
            code = UUID.randomUUID()
                    .toString()
                    .substring(0, 6)
                    .toUpperCase();
        } while (rooms.containsKey(code));

        return code;
    }

    private String generatePlayerId() {
        return UUID.randomUUID().toString();
    }

    private String resolveHostIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();

            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();

                if (!networkInterface.isUp() || networkInterface.isLoopback() || networkInterface.isVirtual()) {
                    continue;
                }

                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();

                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();

                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }

            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception exception) {
            return "localhost";
        }
    }
}