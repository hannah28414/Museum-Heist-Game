package com.adv.heist.network;

import com.adv.heist.network.dto.GameStateMessage;
import com.adv.heist.network.dto.RoomEventMessage;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.function.Consumer;

public class WebSocketClient {

    private static WebSocketClient instance;

    private StompSession stompSession;

    private Consumer<RoomEventMessage> roomEventCallback;
    private Consumer<GameStateMessage> gameStateCallback;
    private Runnable onConnected;

    private WebSocketClient() {
    }

    public static WebSocketClient getInstance() {
        if (instance == null) {
            instance = new WebSocketClient();
        }

        return instance;
    }

    public void setRoomEventCallback(Consumer<RoomEventMessage> callback) {
        this.roomEventCallback = callback;
    }

    public void setGameStateCallback(Consumer<GameStateMessage> callback) {
        this.gameStateCallback = callback;
    }

    public void setOnConnected(Runnable callback) {
        this.onConnected = callback;
    }

    public void disconnect() {
        if (stompSession != null && stompSession.isConnected()) {
            stompSession.disconnect();
            stompSession = null;
            System.out.println("WS: Disconnected from server.");
        }
    }

    public void connect() {
        try {
            NetworkManager net = NetworkManager.getInstance();

            String wsUrl = net.getWebSocketUrl();

            StandardWebSocketClient standardClient = new StandardWebSocketClient();

            WebSocketStompClient stompClient = new WebSocketStompClient(standardClient);
            stompClient.setMessageConverter(new MappingJackson2MessageConverter());

            ThreadPoolTaskScheduler taskScheduler = new ThreadPoolTaskScheduler();
            taskScheduler.initialize();
            stompClient.setTaskScheduler(taskScheduler);
            stompClient.setDefaultHeartbeat(new long[]{0, 0});

            System.out.println("WS: Connecting STOMP to " + wsUrl);

            stompClient.connectAsync(wsUrl, new StompSessionHandlerAdapter() {

                @Override
                public void afterConnected(StompSession session, StompHeaders headers) {
                    System.out.println("WS: Connected successfully.");

                    stompSession = session;

                    subscribeToRoomEvents(session, net.getRoomCode());
                    subscribeToGameState(session, net.getRoomCode());

                    if (onConnected != null) {
                        onConnected.run();
                    }
                }

                @Override
                public void handleTransportError(StompSession session, Throwable exception) {
                    System.err.println("WS TRANSPORT ERROR:");
                    exception.printStackTrace();
                }

                @Override
                public void handleException(
                        StompSession session,
                        StompCommand command,
                        StompHeaders headers,
                        byte[] payload,
                        Throwable exception
                ) {
                    System.err.println("WS STOMP ERROR:");
                    exception.printStackTrace();
                }

            }).exceptionally(ex -> {
                System.err.println("WS CONNECTION FAILED:");
                ex.printStackTrace();
                return null;
            });

        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void subscribeToRoomEvents(StompSession session, String roomCode) {
        String topic = "/topic/rooms/" + roomCode;

        session.subscribe(topic, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return RoomEventMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                System.out.println("WS ROOM EVENT RECEIVED");

                if (roomEventCallback != null) {
                    roomEventCallback.accept((RoomEventMessage) payload);
                }
            }
        });

        System.out.println("WS: Subscribed to " + topic);
    }

    private void subscribeToGameState(StompSession session, String roomCode) {
        String topic = "/topic/game/" + roomCode;

        session.subscribe(topic, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return GameStateMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                if (gameStateCallback != null) {
                    gameStateCallback.accept((GameStateMessage) payload);
                }
            }
        });

        System.out.println("WS: Subscribed to " + topic);
    }

    public void sendInput(boolean up, boolean down, boolean left, boolean right) {
        if (stompSession == null || !stompSession.isConnected()) {
            return;
        }

        NetworkManager net = NetworkManager.getInstance();

        PlayerInputMessage inputMessage = new PlayerInputMessage(
                net.getRoomCode(),
                net.getPlayerId(),
                up,
                down,
                left,
                right
        );

        stompSession.send("/app/game/input", inputMessage);
    }

    private record PlayerInputMessage(
            String roomCode,
            String playerId,
            boolean up,
            boolean down,
            boolean left,
            boolean right
    ) {
    }
}