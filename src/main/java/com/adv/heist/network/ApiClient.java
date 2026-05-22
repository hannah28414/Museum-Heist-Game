package com.adv.heist.network;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

public class ApiClient {

    private static final HttpClient httpClient = HttpClient.newHttpClient();
    private static final ObjectMapper mapper = new ObjectMapper();

    private static String getBaseUrl() {
        return NetworkManager.getInstance().getApiBaseUrl();
    }

    // --- 1. CREATE ROOM (HOST) ---
    public static boolean createRoom(String playerName, String characterId) {
        try {
            String jsonPayload = String.format(
                    "{\"playerName\":\"%s\", \"characterId\":\"%s\"}",
                    playerName,
                    characterId
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(getBaseUrl() + "/rooms/create"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                JsonNode root = mapper.readTree(response.body());

                NetworkManager net = NetworkManager.getInstance();
                net.setRoomCode(root.get("roomCode").asText());
                net.setHostPlayerId(root.get("hostPlayerId").asText());
                net.setPlayerId(root.get("hostPlayerId").asText());
                net.setPlayerName(playerName);
                net.setCharacterId(characterId);
                net.setSpawnIndex(1);
                net.setHost(true);

                System.out.println("SUCCESS: Created Room " + net.getRoomCode());
                return true;
            } else {
                System.out.println("FAILED to create room: " + response.body());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    public static void distractGuard() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot distract guard: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot distract guard: playerId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/guard/distract";

            Map<String, String> body = new HashMap<>();
            body.put("playerId", playerId);

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Distract guard status: " + response.statusCode());
            System.out.println("Distract guard response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to distract guard");
            exception.printStackTrace();
        }
    }

    public static void holdLaserButton() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot hold laser button: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot hold laser button: playerId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/laser-button/hold";

            Map<String, String> body = new HashMap<>();
            body.put("playerId", playerId);

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Hold laser button status: " + response.statusCode());
            System.out.println("Hold laser button response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to hold laser button");
            exception.printStackTrace();
        }
    }

    public static void attackPlayer(String targetPlayerId) {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot attack: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot attack: playerId is missing");
                return;
            }

            if (targetPlayerId == null || targetPlayerId.isBlank()) {
                System.err.println("Cannot attack: targetPlayerId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/attack";

            Map<String, String> body = new HashMap<>();
            body.put("attackerPlayerId", playerId);
            body.put("targetPlayerId", targetPlayerId);

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Attack status: " + response.statusCode());
            System.out.println("Attack response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to attack player");
            exception.printStackTrace();
        }
    }

    public static void pickupDroppedLoot() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot pick up loot: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot pick up loot: playerId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/loot/pickup";

            Map<String, String> body = new HashMap<>();
            body.put("playerId", playerId);

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Pickup loot status: " + response.statusCode());
            System.out.println("Pickup loot response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to pick up dropped loot");
            exception.printStackTrace();
        }
    }

    public static void dropBananaTrap() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot drop trap: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot drop trap: playerId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/trap/drop";

            Map<String, String> body = new HashMap<>();
            body.put("playerId", playerId);
            body.put("type", "BANANA");

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Drop banana status: " + response.statusCode());
            System.out.println("Drop banana response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to drop banana trap");
            exception.printStackTrace();
        }
    }

    public static void startBetrayalCutscene() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot start betrayal cutscene: roomCode is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/betrayal-cutscene";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Start betrayal cutscene status: " + response.statusCode());
            System.out.println("Start betrayal cutscene response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to start betrayal cutscene");
            exception.printStackTrace();
        }
    }

    public static void releaseLaserButton() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot release laser button: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot release laser button: playerId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/laser-button/release";

            Map<String, String> body = new HashMap<>();
            body.put("playerId", playerId);

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Release laser button status: " + response.statusCode());
            System.out.println("Release laser button response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to release laser button");
            exception.printStackTrace();
        }
    }

    // --- 2. JOIN ROOM (CLIENT) ---
    public static boolean joinRoom(String roomCode, String playerName, String characterId) {
        try {
            String jsonPayload = String.format(
                    "{\"playerName\":\"%s\", \"characterId\":\"%s\"}",
                    playerName,
                    characterId
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(getBaseUrl() + "/rooms/" + roomCode + "/join"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                JsonNode root = mapper.readTree(response.body());

                NetworkManager net = NetworkManager.getInstance();
                net.setRoomCode(root.get("roomCode").asText());
                net.setPlayerId(root.get("playerId").asText());
                net.setSpawnIndex(root.get("spawnIndex").asInt());
                net.setPlayerName(playerName);
                net.setCharacterId(characterId);
                net.setHost(false);

                System.out.println("SUCCESS: Joined Room " + net.getRoomCode() + " as Player " + net.getSpawnIndex());
                return true;
            } else {
                System.out.println("FAILED to join room: " + response.body());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    // --- 3. SET READY ---
    public static boolean setReady(boolean isReady) {
        try {
            NetworkManager net = NetworkManager.getInstance();

            String jsonPayload = String.format(
                    "{\"playerId\":\"%s\", \"ready\":%b}",
                    net.getPlayerId(),
                    isReady
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(getBaseUrl() + "/rooms/" + net.getRoomCode() + "/ready"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                System.out.println("SUCCESS: You are now READY.");
                return true;
            } else {
                System.out.println("FAILED to ready up: " + response.body());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    // --- 4. START GAME (HOST ONLY) ---
    public static boolean startGame() {
        try {
            NetworkManager net = NetworkManager.getInstance();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            getBaseUrl()
                                    + "/rooms/"
                                    + net.getRoomCode()
                                    + "/start?hostPlayerId="
                                    + net.getHostPlayerId()
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {
                System.out.println("SUCCESS: Host started the game!");
                return true;
            } else {
                System.out.println("FAILED to start game: " + response.body());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    public static void releaseGuard() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot release guard: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot release guard: playerId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/guard/release";

            Map<String, String> body = new HashMap<>();
            body.put("playerId", playerId);

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Release guard status: " + response.statusCode());
            System.out.println("Release guard response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to release guard");
            exception.printStackTrace();
        }
    }

    public static void collectLootItem(String lootItemId) {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();
            String playerId = NetworkManager.getInstance().getPlayerId();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot collect loot: roomCode is missing");
                return;
            }

            if (playerId == null || playerId.isBlank()) {
                System.err.println("Cannot collect loot: playerId is missing");
                return;
            }

            if (lootItemId == null || lootItemId.isBlank()) {
                System.err.println("Cannot collect loot: lootItemId is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/loot/collect";

            Map<String, String> body = new HashMap<>();
            body.put("playerId", playerId);
            body.put("lootItemId", lootItemId);

            String requestBody = mapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Collect loot status: " + response.statusCode());
            System.out.println("Collect loot response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to collect loot");
            exception.printStackTrace();
        }
    }

    public static void changePhaseToCoopHeist() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();

            if (roomCode == null || roomCode.isBlank()) {
                System.err.println("Cannot change phase to COOP_HEIST: roomCode is missing");
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/phase/COOP_HEIST";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Change phase to COOP_HEIST status: " + response.statusCode());
            System.out.println("Change phase to COOP_HEIST response: " + response.body());

        } catch (Exception exception) {
            System.err.println("Failed to change phase to COOP_HEIST");
            exception.printStackTrace();
        }
    }

    public static void startBetrayalEscape() {
        try {
            String roomCode = NetworkManager.getInstance().getRoomCode();

            if (roomCode == null || roomCode.isBlank()) {
                return;
            }

            String url = getBaseUrl() + "/game/" + roomCode + "/betrayal-escape";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Start betrayal escape status: " + response.statusCode());
            System.out.println("Start betrayal escape response: " + response.body());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}