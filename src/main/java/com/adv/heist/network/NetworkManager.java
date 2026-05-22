package com.adv.heist.network;

import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class NetworkManager {

    private static final NetworkManager instance = new NetworkManager();

    public static NetworkManager getInstance() {
        return instance;
    }

    private String hostIp = "localhost";
    private int serverPort = 8080;

    private String roomCode;
    private String playerId;
    private String hostPlayerId;
    private String playerName;
    private String characterId;
    private int spawnIndex;
    private boolean isHost;
    private String currentPhase;

    private NetworkManager() {
    }

    public void configureHostMode() {
        setHostIp("localhost");
        setHost(true);
    }

    public void configureJoinMode(String serverAddress) {
        setHostIp(serverAddress);
        setHost(false);
    }

    public void resetSession() {
        roomCode = null;
        playerId = null;
        hostPlayerId = null;
        playerName = null;
        characterId = null;
        spawnIndex = 0;
        isHost = false;
        currentPhase = null;
    }

    public String getApiBaseUrl() {
        return "http://" + hostIp + ":" + serverPort + "/api";
    }

    public String getWebSocketUrl() {
        return "ws://" + hostIp + ":" + serverPort + "/ws";
    }

    public String getDisplayServerAddress() {
        return hostIp + ":" + serverPort;
    }

    public String getLocalLanIpAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();

            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();

                if (!networkInterface.isUp() || networkInterface.isLoopback() || networkInterface.isVirtual()) {
                    continue;
                }

                Enumeration<java.net.InetAddress> addresses = networkInterface.getInetAddresses();

                while (addresses.hasMoreElements()) {
                    java.net.InetAddress address = addresses.nextElement();

                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception exception) {
            System.err.println("Could not detect LAN IP address.");
            exception.printStackTrace();
        }

        return "localhost";
    }

    private String normalizeServerAddress(String serverAddress) {
        if (serverAddress == null || serverAddress.isBlank()) {
            return "localhost";
        }

        String value = serverAddress.trim();

        value = value.replace("http://", "");
        value = value.replace("https://", "");
        value = value.replace("ws://", "");
        value = value.replace("wss://", "");

        int slashIndex = value.indexOf('/');
        if (slashIndex >= 0) {
            value = value.substring(0, slashIndex);
        }

        int colonIndex = value.indexOf(':');
        if (colonIndex >= 0) {
            String portPart = value.substring(colonIndex + 1);
            value = value.substring(0, colonIndex);

            try {
                serverPort = Integer.parseInt(portPart);
            } catch (NumberFormatException ignored) {
                serverPort = 8080;
            }
        } else {
            serverPort = 8080;
        }

        return value.isBlank() ? "localhost" : value;
    }

    public String getHostIp() {
        return hostIp;
    }

    public void setHostIp(String hostIp) {
        this.hostIp = normalizeServerAddress(hostIp);
    }

    public int getServerPort() {
        return serverPort;
    }

    public void setServerPort(int serverPort) {
        this.serverPort = serverPort <= 0 ? 8080 : serverPort;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public void setRoomCode(String roomCode) {
        this.roomCode = roomCode;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public String getHostPlayerId() {
        return hostPlayerId;
    }

    public void setHostPlayerId(String hostPlayerId) {
        this.hostPlayerId = hostPlayerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getCharacterId() {
        return characterId;
    }

    public void setCharacterId(String characterId) {
        this.characterId = characterId;
    }

    public int getSpawnIndex() {
        return spawnIndex;
    }

    public void setSpawnIndex(int spawnIndex) {
        this.spawnIndex = spawnIndex;
    }

    public boolean isHost() {
        return isHost;
    }

    public void setHost(boolean host) {
        isHost = host;
    }

    public String getCurrentPhase() {
        return currentPhase;
    }

    public void setCurrentPhase(String currentPhase) {
        this.currentPhase = currentPhase;
    }
}