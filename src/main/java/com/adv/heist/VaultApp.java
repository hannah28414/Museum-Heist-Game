package com.adv.heist;

import com.adv.heist.network.ApiClient;
import com.adv.heist.network.NetworkManager;
import com.adv.heist.network.WebSocketClient;
import com.adv.heist.network.dto.GameStateMessage;
import com.adv.heist.network.dto.GuardState;
import com.adv.heist.network.dto.LootItemState;
import com.adv.heist.network.dto.LootState;
import com.adv.heist.network.dto.Museum1GuardState;
import com.adv.heist.network.dto.PlayerState;
import com.adv.heist.network.dto.RoomEventMessage;
import com.adv.heist.network.dto.TrapState;
import com.almasb.fxgl.app.GameApplication;
import com.almasb.fxgl.app.GameSettings;
import com.almasb.fxgl.app.scene.FXGLMenu;
import com.almasb.fxgl.app.scene.MenuType;
import com.almasb.fxgl.app.scene.SceneFactory;
import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.entity.components.CollidableComponent;
import com.almasb.fxgl.input.UserAction;
import com.almasb.fxgl.physics.BoundingShape;
import com.almasb.fxgl.physics.CollisionHandler;
import com.almasb.fxgl.physics.HitBox;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.almasb.fxgl.dsl.FXGL.*;

public class VaultApp extends GameApplication {

    private static final int WINDOW_WIDTH = 1024;
    private static final int WINDOW_HEIGHT = 720;

    private static final int MUSEUM_1_WIDTH = 1024;
    private static final int MUSEUM_1_HEIGHT = 2080;

    private static final int MUSEUM_2_WIDTH = 1280;
    private static final int MUSEUM_2_HEIGHT = 1088;

    private static final int PLAYER_HITBOX_SIZE = 30;

    private static final long MOVEMENT_SEND_INTERVAL_MS = 35;

    private static final double LASER_BUTTON_X = 492;
    private static final double LASER_BUTTON_Y = 439;
    private static final double LASER_BUTTON_W = 35;
    private static final double LASER_BUTTON_H = 24;
    private static final double LASER_BUTTON_CLIENT_RANGE = 90;

    private static final double LOOT_CLIENT_RANGE = 75;
    private static final double BETRAYAL_ATTACK_CLIENT_RANGE = 90.0;
    private static final double DROPPED_LOOT_CLIENT_RANGE = 80.0;

    private final Map<String, Entity> networkPlayers = new HashMap<>();
    private final Map<String, Entity> museum1GuardEntities = new HashMap<>();
    private final Map<String, Entity> museum2GuardEntities = new HashMap<>();
    private final Map<String, Entity> lootEntities = new HashMap<>();
    private final Map<String, Entity> trapEntities = new HashMap<>();

    private Entity localPlayer;
    private Entity droppedMainLootEntity;

    private GameStateMessage latestGameState;

    private boolean levelLoaded = false;
    private String currentLoadedMap = null;

    private boolean upPressed = false;
    private boolean downPressed = false;
    private boolean leftPressed = false;
    private boolean rightPressed = false;

    private boolean inCutscene = false;
    private CutsceneOverlay activeCutscene = null;
    private String lastSeenPhase = "WAITING_LOBBY";

    private boolean laserButtonHeldLocally = false;
    private boolean museum1GuardHeldLocally = false;

    private VBox interactPromptBox;
    private Text interactPromptText;

    private Text lootCounterText;
    private Text controlsText;

    private VBox lootHoldBox;
    private ProgressIndicator lootHoldIndicator;
    private Text lootHoldText;

    private PauseTransition lootHoldTimer;
    private LootItemState pendingLootItem;
    private boolean lootHoldActive = false;

    private VBox capturedOverlayBox;
    private Text capturedText;

    private long lastMovementSentAt = 0;

    private VBox lobbyPlayerList;
    private Button lobbyStartBtn;
    private boolean isReadyLocally = false;

    // Music Management
    private com.almasb.fxgl.audio.Music currentMusic = null;
    private String currentTrackName = "";

    @Override
    protected void initSettings(GameSettings settings) {
        settings.setWidth(WINDOW_WIDTH);
        settings.setHeight(WINDOW_HEIGHT);
        settings.setTitle("The Great Museum Heist");

        // Enable standard Game Menu (ESC), but override it with our clean custom design
        settings.setGameMenuEnabled(true);
        settings.setSceneFactory(new SceneFactory() {
            @Override
            public FXGLMenu newGameMenu() {
                return new CustomGameMenu();
            }
        });
    }

    // --- Custom ESC Menu ---
    private class CustomGameMenu extends FXGLMenu {
        public CustomGameMenu() {
            super(MenuType.GAME_MENU);

            Rectangle bg = new Rectangle(WINDOW_WIDTH, WINDOW_HEIGHT, Color.color(0, 0, 0, 0.85));

            Text title = new Text("PAUSED");
            title.setFill(Color.WHITE);
            title.setFont(Font.font("Courier New", FontWeight.BOLD, 48));

            Button btnResume = new Button("RESUME");
            btnResume.setStyle("-fx-background-color: #004d40; -fx-text-fill: white; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-padding: 10 30; -fx-font-size: 16px; -fx-cursor: hand;");
            btnResume.setOnAction(e -> fireResume());

            Button btnQuit = new Button("QUIT TO LOBBY");
            btnQuit.setStyle("-fx-background-color: #aa0000; -fx-text-fill: white; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-padding: 10 30; -fx-font-size: 16px; -fx-cursor: hand;");
            btnQuit.setOnAction(e -> {
                fireResume(); // close the menu UI first
                quitToMenu();
            });

            Text audioText = new Text("Music Volume");
            audioText.setFill(Color.GOLD);
            audioText.setFont(Font.font("Courier New", FontWeight.BOLD, 18));

            Slider audioSlider = new Slider(0, 1, 0.5);
            FXGL.getSettings().globalMusicVolumeProperty().bindBidirectional(audioSlider.valueProperty());

            VBox menuBox = new VBox(25, title, btnResume, audioText, audioSlider, btnQuit);
            menuBox.setAlignment(Pos.CENTER);
            menuBox.setTranslateX(WINDOW_WIDTH / 2.0 - 150);
            menuBox.setTranslateY(WINDOW_HEIGHT / 2.0 - 150);
            menuBox.setPrefWidth(300);

            getContentRoot().getChildren().addAll(bg, menuBox);
        }
    }

    // --- Music Manager ---
    // --- Music Manager ---
    private void playTrack(String trackName) {
        if (currentTrackName.equals(trackName)) {
            return;
        }

        if (currentMusic != null) {
            FXGL.getAudioPlayer().stopMusic(currentMusic);
            currentMusic = null;
        }

        if (trackName == null || trackName.isBlank()) {
            currentTrackName = "";
            return;
        }

        try {
            // Now expecting .wav files in your assets/music/ folder
            currentMusic = FXGL.getAssetLoader().loadMusic(trackName);
            FXGL.getAudioPlayer().loopMusic(currentMusic);
            currentTrackName = trackName;
        } catch (Exception e) {
            System.out.println("Warning: Could not load music track -> " + trackName);
            currentTrackName = "";
        }
    }

    // --- Quit Logic ---
    private void quitToMenu() {
        WebSocketClient.getInstance().disconnect();

        playTrack("menu_theme.wav"); // Changed to .wav

        levelLoaded = false;
        currentLoadedMap = null;
        inCutscene = false;
        lastSeenPhase = "WAITING_LOBBY";
        latestGameState = null;

        getGameWorld().getEntitiesCopy().forEach(Entity::removeFromWorld);
        getGameScene().clearUINodes();
        getGameScene().getViewport().unbind();
        getGameScene().getViewport().setX(0);
        getGameScene().getViewport().setY(0);

        initUI();
    }

    @Override
    protected void initGame() {
        getGameWorld().addEntityFactory(new HeistFactory());
        getGameScene().setBackgroundColor(Color.BLACK);
    }

    @Override
    protected void initPhysics() {
        getPhysicsWorld().setGravity(0, 0);

        getPhysicsWorld().addCollisionHandler(new CollisionHandler(HeistType.PLAYER, HeistType.LASER) {
            @Override
            protected void onCollisionBegin(Entity player, Entity laser) {
                if (player == localPlayer) {
                    System.out.println("Local player touched a laser.");
                }
            }
        });
    }

    @Override
    protected void initUI() {
        playTrack("menu_theme.wav");

        var bg = FXGL.texture("menu_bg.png", WINDOW_WIDTH, WINDOW_HEIGHT);
        addUINode(bg);

        Text title = new Text("THE GRAND ROBBERY");
        title.setFont(Font.font("Courier New", FontWeight.BOLD, 54));
        title.setFill(Color.web("#FFD700"));
        title.setEffect(new javafx.scene.effect.DropShadow(15, Color.BLACK));

        VBox titleBox = new VBox(title);
        titleBox.setPrefWidth(WINDOW_WIDTH);
        titleBox.setAlignment(Pos.CENTER);
        titleBox.setTranslateY(60);
        addUINode(titleBox);

        VBox mainMenu = new VBox(15);
        mainMenu.setPrefWidth(360);
        mainMenu.setTranslateX((WINDOW_WIDTH - 360) / 2.0);
        mainMenu.setTranslateY(160);
        mainMenu.setStyle("-fx-background-color: rgba(0, 0, 0, 0.85); -fx-padding: 25px; -fx-border-color: rgba(0, 255, 204, 0.3); -fx-border-width: 1.5px; -fx-background-radius: 10px; -fx-border-radius: 10px;");
        mainMenu.setAlignment(Pos.CENTER);

        String inputStyle = "-fx-background-color: #1a1a1a; -fx-text-fill: #00ffcc; -fx-border-color: #333; -fx-border-radius: 4px; -fx-background-radius: 4px; -fx-font-family: 'Courier New'; -fx-font-weight: bold;";
        String buttonStyle = "-fx-background-color: #004d40; -fx-text-fill: white; -fx-border-color: rgba(0, 255, 204, 0.6); -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand; -fx-font-size: 14px; -fx-padding: 8px;";

        TextField nameInput = new TextField("Thief_" + (int) (Math.random() * 100));
        nameInput.setPromptText("Character Name");
        nameInput.setStyle(inputStyle);
        nameInput.setMaxWidth(260);

        Text skinLabel = new Text("Choose your skin:");
        skinLabel.setFont(Font.font("Courier New", FontWeight.BOLD, 14));
        skinLabel.setFill(Color.LIGHTGRAY);

        Map<String, String> skinMap = new java.util.LinkedHashMap<>();
        skinMap.put("Da3bool", "thief_01");
        skinMap.put("7alteta", "thief_02");
        skinMap.put("Nayera", "thief_03");

        ChoiceBox<String> characterChoice = new ChoiceBox<>();
        characterChoice.getItems().addAll(skinMap.keySet());
        characterChoice.setValue("Da3bool");
        characterChoice.setStyle(inputStyle);
        characterChoice.setMaxWidth(260);

        javafx.scene.image.ImageView skinPreview = new javafx.scene.image.ImageView();
        skinPreview.setFitWidth(64);
        skinPreview.setFitHeight(128);

        characterChoice.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            String internalFileName = skinMap.get(newVal) + ".png";

            try {
                javafx.scene.image.Image spriteSheet = FXGL.image(internalFileName);
                skinPreview.setImage(spriteSheet);
                skinPreview.setViewport(new javafx.geometry.Rectangle2D(3 * 32, 0, 32, 64));
            } catch (Exception ex) {
                System.out.println("Could not load preview for " + internalFileName);
            }
        });

        characterChoice.getSelectionModel().selectFirst();

        Button hostBtn = new Button("HOST GAME ON THIS PC");
        hostBtn.setStyle(buttonStyle);
        hostBtn.setPrefWidth(260);
        hostBtn.setOnAction(e -> {
            String internalId = skinMap.get(characterChoice.getValue());

            NetworkManager.getInstance().resetSession();
            NetworkManager.getInstance().configureHostMode();

            WebSocketClient.getInstance().disconnect();

            if (ApiClient.createRoom(nameInput.getText(), internalId)) {
                connectAndShowLobby();
            }
        });

        Text localIpText = new Text("Your LAN IP: " + NetworkManager.getInstance().getLocalLanIpAddress());
        localIpText.setFont(Font.font("Courier New", FontWeight.BOLD, 12));
        localIpText.setFill(Color.LIGHTGREEN);

        Text separator = new Text("----- OR JOIN LAN GAME -----");
        separator.setFont(Font.font("Courier New", FontWeight.BOLD, 14));
        separator.setFill(Color.GRAY);

        TextField hostIpInput = new TextField();
        hostIpInput.setPromptText("Host IP, example: 192.168.1.10");
        hostIpInput.setStyle(inputStyle);
        hostIpInput.setMaxWidth(260);

        TextField roomInput = new TextField();
        roomInput.setPromptText("Enter Room Code");
        roomInput.setStyle(inputStyle);
        roomInput.setMaxWidth(260);

        Button joinBtn = new Button("JOIN LAN GAME");
        joinBtn.setStyle(buttonStyle);
        joinBtn.setPrefWidth(260);
        joinBtn.setOnAction(e -> {
            String internalId = skinMap.get(characterChoice.getValue());

            NetworkManager.getInstance().resetSession();
            NetworkManager.getInstance().configureJoinMode(hostIpInput.getText());

            WebSocketClient.getInstance().disconnect();

            if (ApiClient.joinRoom(roomInput.getText().trim(), nameInput.getText(), internalId)) {
                connectAndShowLobby();
            }
        });

        mainMenu.getChildren().addAll(
                nameInput,
                skinLabel,
                characterChoice,
                skinPreview,
                hostBtn,
                localIpText,
                separator,
                hostIpInput,
                roomInput,
                joinBtn
        );

        addUINode(mainMenu);
    }

    private void connectAndShowLobby() {
        getGameScene().clearUINodes();

        var bg = FXGL.texture("menu_bg.png", WINDOW_WIDTH, WINDOW_HEIGHT);
        addUINode(bg);

        NetworkManager net = NetworkManager.getInstance();

        VBox lobbyMenu = new VBox(20);
        lobbyMenu.setTranslateX(WINDOW_WIDTH / 2.0 - 200);
        lobbyMenu.setTranslateY(WINDOW_HEIGHT / 4.0);
        lobbyMenu.setStyle("-fx-background-color: rgba(15, 15, 15, 0.9); -fx-padding: 30px; -fx-border-color: #00ffcc; -fx-border-width: 2px; -fx-background-radius: 5px; -fx-border-radius: 5px;");
        lobbyMenu.setAlignment(Pos.CENTER);
        lobbyMenu.setPrefWidth(400);

        String textStyle = "-fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-font-size: 16px;";
        String buttonStyle = "-fx-background-color: #222; -fx-text-fill: white; -fx-border-color: #00ffcc; -fx-border-width: 1px; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand; -fx-font-size: 14px;";
        String readyStyle = "-fx-background-color: #004d40; -fx-text-fill: white; -fx-border-color: #00ffcc; -fx-border-width: 1px; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand; -fx-font-size: 14px;";
        String unreadyStyle = "-fx-background-color: #4d0000; -fx-text-fill: #ff6666; -fx-border-color: #ff0000; -fx-border-width: 1px; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand; -fx-font-size: 14px;";

        Text titleText = new Text("LOBBY DASHBOARD");
        titleText.setFont(Font.font("Courier New", FontWeight.BOLD, 24));
        titleText.setFill(Color.WHITE);
        titleText.setEffect(new javafx.scene.effect.DropShadow(3, Color.BLACK));

        Text serverText = new Text("SERVER: " + net.getDisplayServerAddress());
        serverText.setStyle(textStyle);
        serverText.setFill(Color.LIGHTGREEN);

        Text shareText = new Text();

        if (net.isHost()) {
            shareText.setText(
                    "SHARE WITH PLAYERS:\n" +
                            "HOST IP: " + net.getLocalLanIpAddress() + "\n" +
                            "ROOM CODE: " + net.getRoomCode()
            );
        } else {
            shareText.setText("CONNECTED TO HOST: " + net.getHostIp());
        }

        shareText.setFont(Font.font("Courier New", FontWeight.BOLD, 14));
        shareText.setFill(Color.web("#00ffcc"));
        shareText.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Text roomText = new Text("ROOM CODE: " + net.getRoomCode());
        roomText.setStyle(textStyle);
        roomText.setFill(Color.web("#00ffcc"));

        lobbyPlayerList = new VBox(5);
        lobbyPlayerList.setAlignment(Pos.CENTER);
        lobbyPlayerList.setStyle("-fx-background-color: rgba(0,0,0,0.5); -fx-padding: 10px; -fx-border-color: #555; -fx-border-radius: 5px;");

        Text statusText = new Text("Connecting...");
        statusText.setStyle(textStyle);
        statusText.setFill(Color.YELLOW);

        Button readyBtn = new Button("READY UP");
        readyBtn.setStyle(readyStyle);
        readyBtn.setPrefWidth(260);
        readyBtn.setDisable(true);
        readyBtn.setOnAction(e -> {
            isReadyLocally = !isReadyLocally;
            ApiClient.setReady(isReadyLocally);

            if (isReadyLocally) {
                readyBtn.setText("CANCEL READY");
                readyBtn.setStyle(unreadyStyle);
            } else {
                readyBtn.setText("READY UP");
                readyBtn.setStyle(readyStyle);
            }
        });

        lobbyStartBtn = new Button("START GAME");
        lobbyStartBtn.setStyle(buttonStyle);
        lobbyStartBtn.setPrefWidth(260);
        lobbyStartBtn.setDisable(true);
        lobbyStartBtn.setOnAction(e -> ApiClient.startGame());

        if (!net.isHost()) {
            lobbyStartBtn.setVisible(false);
            lobbyStartBtn.setManaged(false);
        }

        Button backBtn = new Button("RETURN TO MENU");
        backBtn.setStyle("-fx-background-color: #444; -fx-text-fill: white; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand; -fx-font-size: 14px;");
        backBtn.setPrefWidth(260);
        backBtn.setOnAction(e -> quitToMenu());

        lobbyMenu.getChildren().addAll(
                titleText,
                serverText,
                shareText,
                roomText,
                lobbyPlayerList,
                statusText,
                readyBtn,
                lobbyStartBtn,
                backBtn
        );

        addUINode(lobbyMenu);

        WebSocketClient ws = WebSocketClient.getInstance();

        ws.setOnConnected(() -> Platform.runLater(() -> {
            statusText.setText("CONNECTED");
            statusText.setFill(Color.LIME);
            readyBtn.setDisable(false);
        }));

        ws.setRoomEventCallback(this::handleRoomEvent);
        ws.setGameStateCallback(gameState -> Platform.runLater(() -> handleGameState(gameState)));

        ws.connect();
    }

    private void updateLobbyDashboard(JsonNode roomNode) {
        if (lobbyPlayerList == null || roomNode == null) {
            return;
        }

        lobbyPlayerList.getChildren().clear();

        JsonNode playersNode = roomNode.get("players");

        if (playersNode != null && playersNode.isObject()) {
            playersNode.fields().forEachRemaining(entry -> {
                JsonNode player = entry.getValue();

                String name = player.has("playerName") ? player.get("playerName").asText() : "Unknown";
                boolean ready = player.has("ready") && player.get("ready").asBoolean();
                boolean host = player.has("host") && player.get("host").asBoolean();

                Text playerText = new Text((host ? "[HOST] " : "") + name + " - " + (ready ? "READY" : "WAITING"));
                playerText.setFont(Font.font("Courier New", FontWeight.BOLD, 14));
                playerText.setFill(ready ? Color.LIME : Color.GRAY);

                lobbyPlayerList.getChildren().add(playerText);
            });
        }
    }

    private void playCutscene(String videoFile, List<String> scriptLines, Runnable onFinished) {
        if (inCutscene) {
            return;
        }

        inCutscene = true;

        activeCutscene = new CutsceneOverlay(videoFile, scriptLines, () -> {
            getGameScene().removeUINode(activeCutscene);
            activeCutscene = null;
            inCutscene = false;

            resetMovementFlags();

            if (onFinished != null) {
                onFinished.run();
            }
        });

        addUINode(activeCutscene);
        activeCutscene.start();
    }

    private void handleRoomEvent(RoomEventMessage event) {
        if (event == null || event.getType() == null) {
            return;
        }

        if (event.getRoom() != null) {
            Platform.runLater(() -> {
                updateLobbyDashboard(event.getRoom());

                if (lobbyStartBtn != null && NetworkManager.getInstance().isHost()) {
                    boolean canStart = event.getRoom().has("canStart")
                            && event.getRoom().get("canStart").asBoolean();

                    lobbyStartBtn.setDisable(!canStart);

                    if (canStart) {
                        lobbyStartBtn.setStyle("-fx-background-color: #004d40; -fx-text-fill: #00ffcc; -fx-border-color: #00ffcc; -fx-border-width: 2px; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand;");
                    } else {
                        lobbyStartBtn.setStyle("-fx-background-color: #222; -fx-text-fill: gray; -fx-border-color: #444; -fx-border-width: 1px; -fx-font-family: 'Courier New'; -fx-font-weight: bold;");
                    }
                }
            });
        }

        if ("MATCH_STARTED".equals(event.getType().toString())) {
            Platform.runLater(() -> {
                playTrack("gameplay_music.wav");
                playCutscene("intro.mp4", List.of(
                        "The target is the Grand Central Museum.",
                        "Museum 1 is heavily guarded. Avoid their flashlights.",
                        "Find the backdoor. We need to reach the Vault."
                ), () -> ApiClient.changePhaseToCoopHeist());
            });
        }
    }

    private void handleGameState(GameStateMessage gameState) {
        if (gameState == null) {
            return;
        }

        latestGameState = gameState;
        NetworkManager.getInstance().setCurrentPhase(gameState.getPhase());
        updateLootCounter(gameState);

        String newPhase = gameState.getPhase();
        String localPlayerMap = resolveLocalPlayerMap(gameState);
        String oldMap = currentLoadedMap;

        if (localPlayerMap != null && !"GAME_OVER".equals(newPhase)) {
            loadLevelIfNeeded(localPlayerMap);
        }

        // Bug Fix: Only play Midway video if NOT Game Over
        if ("museum_2.tmx".equals(localPlayerMap)
                && "museum_1.tmx".equals(oldMap)
                && !inCutscene
                && !"GAME_OVER".equals(newPhase)) {
            playCutscene("midway.mp4", List.of(
                    "You've breached the Vault Wing.",
                    "The loot is scattered here. Beware the laser grid.",
                    "One of you must hold the terminal switch to disable the lasers."
            ), null);
        }

        if ("ALARM_TRIGGERED".equals(newPhase)
                && !"ALARM_TRIGGERED".equals(lastSeenPhase)) {
            lastSeenPhase = newPhase;
            playTrack("alarm_music.wav");
            ApiClient.startBetrayalCutscene();
            return;
        }

        if ("BETRAYAL_CUTSCENE".equals(newPhase)
                && !"BETRAYAL_CUTSCENE".equals(lastSeenPhase)) {
            lastSeenPhase = newPhase;
            playCutscene("betrayal.mp4", List.of(
                    "WARNING: VAULT ALARM TRIGGERED!",
                    "The doors are locking down. The guards are rushing in.",
                    "Every thief for themselves! Grab the main loot and escape!"
            ), () -> {
                resetMovementFlags();
                ApiClient.startBetrayalEscape();
            });
        }

        if ("GAME_OVER".equals(newPhase) && !"GAME_OVER".equals(lastSeenPhase)) {
            lastSeenPhase = newPhase;
            String myId = NetworkManager.getInstance().getPlayerId();

            if (gameState.getWinnerPlayerId() != null) {
                if (gameState.getWinnerPlayerId().equals(myId)) {
                    playTrack("win_music.wav");
                    playCutscene("success.mp4", List.of(
                            "You made it to the extraction point.",
                            "The loot is secured. You left the others behind.",
                            "A successful heist."
                    ), () -> showGameOverMessage(gameState));
                } else {
                    playTrack("loss_music.wav");
                    playCutscene("caught.mp4", List.of(
                            "Betrayed.",
                            "Your partner took the loot and ran.",
                            "You've been left behind."
                    ), () -> showGameOverMessage(gameState));
                }
            } else {
                playTrack("loss_music.wav");
                playCutscene("caught.mp4", List.of(
                        "Busted.",
                        "The authorities have surrounded the building.",
                        "You're going away for a long time."
                ), () -> showGameOverMessage(gameState));
            }
        }

        lastSeenPhase = newPhase;

        if ("GAME_OVER".equals(newPhase)) {
            return;
        }

        updateMuseum1Guards(gameState, localPlayerMap);
        updateMuseum2Guards(gameState, localPlayerMap);
        updateLaserButton(localPlayerMap, gameState);
        updateLootItems(gameState, localPlayerMap);
        updateTraps(gameState, localPlayerMap);
        updateDroppedMainLoot(gameState, localPlayerMap);

        if (!levelLoaded || gameState.getPlayers() == null) {
            return;
        }

        for (PlayerState playerState : gameState.getPlayers()) {
            if (playerState == null) {
                continue;
            }

            if (!safeEquals(localPlayerMap, playerState.getCurrentMap())) {
                removeNetworkPlayer(playerState.getPlayerId());
                continue;
            }

            updateOrCreatePlayer(playerState);
        }

        removeDisconnectedPlayers(gameState, localPlayerMap);

        updateCapturedOverlay();
        updateSpectatorCameraIfCaptured();
    }

    private String resolveLocalPlayerMap(GameStateMessage gameState) {
        PlayerState me = null;
        String myId = NetworkManager.getInstance().getPlayerId();

        if (gameState.getPlayers() != null) {
            for (PlayerState player : gameState.getPlayers()) {
                if (player != null && player.getPlayerId() != null && player.getPlayerId().equals(myId)) {
                    me = player;
                    break;
                }
            }
        }

        if (me != null && me.isCaptured()) {
            for (PlayerState player : gameState.getPlayers()) {
                if (player != null && !player.isCaptured() && !player.isEscaped() && player.getCurrentMap() != null) {
                    return player.getCurrentMap();
                }
            }
        }

        if (me != null && me.getCurrentMap() != null && !me.getCurrentMap().isBlank()) {
            return me.getCurrentMap();
        }
        return gameState.getCurrentMap();
    }

    private PlayerState getLocalPlayerState() {
        if (latestGameState == null || latestGameState.getPlayers() == null) {
            return null;
        }

        String myId = NetworkManager.getInstance().getPlayerId();

        for (PlayerState player : latestGameState.getPlayers()) {
            if (player != null && myId != null && myId.equals(player.getPlayerId())) {
                return player;
            }
        }

        return null;
    }

    private void loadLevelIfNeeded(String mapName) {
        if (mapName == null || mapName.isBlank()) {
            return;
        }

        if (levelLoaded && mapName.equals(currentLoadedMap)) {
            return;
        }

        boolean hadCutscene = (inCutscene && activeCutscene != null);

        if (hadCutscene) {
            getGameScene().removeUINode(activeCutscene);
        }

        getGameScene().clearUINodes();
        getGameWorld().getEntitiesCopy().forEach(Entity::removeFromWorld);

        networkPlayers.clear();
        museum1GuardEntities.clear();
        museum2GuardEntities.clear();
        lootEntities.clear();
        trapEntities.clear();

        localPlayer = null;
        droppedMainLootEntity = null;
        laserButtonHeldLocally = false;
        museum1GuardHeldLocally = false;
        capturedOverlayBox = null;
        capturedText = null;

        cancelLootHoldCollectionSilently();

        setLevelFromMap(mapName);

        if ("museum_2.tmx".equals(mapName)) {
            getGameScene().getViewport().setBounds(0, 0, MUSEUM_2_WIDTH, MUSEUM_2_HEIGHT);
        } else {
            getGameScene().getViewport().setBounds(0, 0, MUSEUM_1_WIDTH, MUSEUM_1_HEIGHT);
        }

        getGameWorld().getEntitiesByType(HeistType.PLAYER).forEach(Entity::removeFromWorld);

        setupHUD();

        if (hadCutscene) {
            getGameScene().addUINode(activeCutscene);
        }

        levelLoaded = true;
        currentLoadedMap = mapName;
    }

    private void updateLaserButton(String localPlayerMap, GameStateMessage gameState) {
        if (!"museum_2.tmx".equals(localPlayerMap)) {
            return;
        }

        getGameWorld().getEntitiesByType(HeistType.LASER).forEach(laser -> {
            if (laser.hasComponent(BlinkingLaserComponent.class)) {
                laser.getComponent(BlinkingLaserComponent.class)
                        .setDisabledByButton(gameState.isVaultLaserDisabled());
            }
        });
    }

    private void updateLootItems(GameStateMessage gameState, String localPlayerMap) {
        if (!"museum_2.tmx".equals(localPlayerMap)) {
            lootEntities.values().forEach(Entity::removeFromWorld);
            lootEntities.clear();
            return;
        }

        if (gameState.getLootItems() == null) {
            return;
        }

        Map<String, Boolean> activeLootIds = new HashMap<>();

        for (LootItemState lootItem : gameState.getLootItems()) {
            if (lootItem == null || lootItem.getLootItemId() == null) {
                continue;
            }

            if (lootItem.isCollected()) {
                Entity old = lootEntities.remove(lootItem.getLootItemId());

                if (old != null) {
                    old.removeFromWorld();
                }

                continue;
            }

            activeLootIds.put(lootItem.getLootItemId(), true);

            Entity lootEntity = lootEntities.get(lootItem.getLootItemId());

            if (lootEntity == null) {
                lootEntity = createLootEntity(lootItem);
                lootEntities.put(lootItem.getLootItemId(), lootEntity);
            }

            lootEntity.setX(lootItem.getX());
            lootEntity.setY(lootItem.getY());
        }

        lootEntities.entrySet().removeIf(entry -> {
            if (!activeLootIds.containsKey(entry.getKey())) {
                entry.getValue().removeFromWorld();
                return true;
            }

            return false;
        });
    }

    private Entity createLootEntity(LootItemState lootItem) {
        return entityBuilder()
                .at(lootItem.getX(), lootItem.getY())
                .zIndex(25)
                .buildAndAttach();
    }

    private void updateTraps(GameStateMessage gameState, String localPlayerMap) {
        if (gameState.getTraps() == null) {
            trapEntities.values().forEach(Entity::removeFromWorld);
            trapEntities.clear();
            return;
        }

        Map<String, Boolean> activeTrapIds = new HashMap<>();

        for (TrapState trap : gameState.getTraps()) {
            if (trap == null || trap.getTrapId() == null) {
                continue;
            }

            if (!trap.isActive()) {
                Entity oldTrap = trapEntities.remove(trap.getTrapId());

                if (oldTrap != null) {
                    oldTrap.removeFromWorld();
                }

                continue;
            }

            if (!safeEquals(localPlayerMap, trap.getCurrentMap())) {
                continue;
            }

            activeTrapIds.put(trap.getTrapId(), true);

            Entity trapEntity = trapEntities.get(trap.getTrapId());

            if (trapEntity == null) {
                trapEntity = createTrapEntity(trap);
                trapEntities.put(trap.getTrapId(), trapEntity);
            }

            trapEntity.setX(trap.getX());
            trapEntity.setY(trap.getY());
        }

        trapEntities.entrySet().removeIf(entry -> {
            if (!activeTrapIds.containsKey(entry.getKey())) {
                entry.getValue().removeFromWorld();
                return true;
            }

            return false;
        });
    }

    private Entity createTrapEntity(TrapState trap) {
        var bananaVisual = FXGL.texture("banana.png", 32, 32);
        return entityBuilder()
                .at(trap.getX(), trap.getY())
                .view(bananaVisual)
                .zIndex(24)
                .buildAndAttach();
    }

    private void updateDroppedMainLoot(GameStateMessage gameState, String localPlayerMap) {
        if (!"BETRAYAL_ESCAPE".equals(gameState.getPhase())) {
            if (droppedMainLootEntity != null) {
                droppedMainLootEntity.removeFromWorld();
                droppedMainLootEntity = null;
            }
            return;
        }

        LootState loot = gameState.getLoot();

        if (loot == null || loot.isCarried()) {
            if (droppedMainLootEntity != null) {
                droppedMainLootEntity.removeFromWorld();
                droppedMainLootEntity = null;
            }

            return;
        }

        if (!safeEquals(localPlayerMap, loot.getCurrentMap())) {
            if (droppedMainLootEntity != null) {
                droppedMainLootEntity.removeFromWorld();
                droppedMainLootEntity = null;
            }

            return;
        }

        if (droppedMainLootEntity == null) {
            droppedMainLootEntity = createDroppedMainLootEntity(loot);
        }

        droppedMainLootEntity.setX(loot.getX());
        droppedMainLootEntity.setY(loot.getY());
    }

    private Entity createDroppedMainLootEntity(LootState loot) {
        var bagVisual = FXGL.texture("money_bag.png", 32, 32);
        return entityBuilder()
                .at(loot.getX(), loot.getY())
                .view(bagVisual)
                .zIndex(26)
                .buildAndAttach();
    }

    private void updateMuseum1Guards(GameStateMessage gameState, String localPlayerMap) {
        if (gameState.getMuseum1Guards() == null) {
            return;
        }

        Map<String, Boolean> activeGuardIds = new HashMap<>();

        for (Museum1GuardState guardState : gameState.getMuseum1Guards()) {
            if (guardState == null || guardState.getGuardId() == null) {
                continue;
            }

            if (!safeEquals(localPlayerMap, guardState.getCurrentMap())) {
                continue;
            }

            activeGuardIds.put(guardState.getGuardId(), true);

            Entity guardEntity = museum1GuardEntities.get(guardState.getGuardId());

            if (guardEntity == null) {
                guardEntity = createMuseum1GuardEntity(guardState);
                museum1GuardEntities.put(guardState.getGuardId(), guardEntity);
            }

            double oldX = guardEntity.getX();
            double oldY = guardEntity.getY();

            guardEntity.setX(guardState.getX());
            guardEntity.setY(guardState.getY());

            updateMuseum1GuardVisual(
                    guardEntity,
                    guardState,
                    guardState.getX() - oldX,
                    guardState.getY() - oldY
            );
        }

        museum1GuardEntities.entrySet().removeIf(entry -> {
            if (!activeGuardIds.containsKey(entry.getKey())) {
                entry.getValue().removeFromWorld();
                return true;
            }

            return false;
        });
    }

    private Entity createMuseum1GuardEntity(Museum1GuardState guardState) {
        Entity guardEntity = entityBuilder()
                .at(guardState.getX(), guardState.getY())
                .with(new GuardAnimationComponent())
                .zIndex(20)
                .buildAndAttach();

        updateMuseum1GuardVisual(guardEntity, guardState, 0, 1);

        return guardEntity;
    }

    private void updateMuseum1GuardVisual(
            Entity guardEntity,
            Museum1GuardState guardState,
            double dx,
            double dy
    ) {
        if (!guardEntity.hasComponent(GuardAnimationComponent.class)) {
            guardEntity.addComponent(new GuardAnimationComponent());
        }

        GuardAnimationComponent animation = guardEntity.getComponent(GuardAnimationComponent.class);

        boolean distracted = "DISTRACTED".equals(guardState.getState());
        boolean chasing = "CHASING".equals(guardState.getState());
        boolean stunned = "STUNNED".equals(guardState.getState());

        animation.setCleared(distracted);
        animation.setMoving(chasing && !stunned);

        if (chasing && !stunned) {
            animation.setDirectionFromDelta(dx, dy);
        }

        guardEntity.setRotation(stunned ? 90 : 0);
    }

    private void updateMuseum2Guards(GameStateMessage gameState, String localPlayerMap) {
        if (gameState.getGuards() == null) {
            return;
        }

        Map<String, Boolean> activeGuardIds = new HashMap<>();

        for (GuardState guardState : gameState.getGuards()) {
            if (guardState == null || guardState.getGuardId() == null) {
                continue;
            }

            if (!safeEquals(localPlayerMap, guardState.getCurrentMap())) {
                continue;
            }

            activeGuardIds.put(guardState.getGuardId(), true);

            Entity guardEntity = museum2GuardEntities.get(guardState.getGuardId());

            if (guardEntity == null) {
                guardEntity = createMuseum2GuardEntity(guardState);
                museum2GuardEntities.put(guardState.getGuardId(), guardEntity);
            }

            double oldX = guardEntity.getX();
            double oldY = guardEntity.getY();

            guardEntity.setX(guardState.getX());
            guardEntity.setY(guardState.getY());

            updateMuseum2GuardVisual(
                    guardEntity,
                    guardState,
                    guardState.getX() - oldX,
                    guardState.getY() - oldY
            );
        }

        museum2GuardEntities.entrySet().removeIf(entry -> {
            if (!activeGuardIds.containsKey(entry.getKey())) {
                entry.getValue().removeFromWorld();
                return true;
            }

            return false;
        });
    }

    private Entity createMuseum2GuardEntity(GuardState guardState) {
        Entity guardEntity = entityBuilder()
                .at(guardState.getX(), guardState.getY())
                .with(new GuardAnimationComponent())
                .zIndex(20)
                .buildAndAttach();

        updateMuseum2GuardVisual(guardEntity, guardState, 0, 1);

        return guardEntity;
    }

    private void updateMuseum2GuardVisual(Entity guardEntity, GuardState guardState, double dx, double dy) {
        if (!guardEntity.hasComponent(GuardAnimationComponent.class)) {
            guardEntity.addComponent(new GuardAnimationComponent());
        }

        GuardAnimationComponent animation = guardEntity.getComponent(GuardAnimationComponent.class);

        boolean stunned = "STUNNED".equals(guardState.getState());

        animation.setCleared(false);
        if (!stunned) {
            animation.setDirectionFromDelta(dx, dy);
        }

        guardEntity.setRotation(stunned ? 90 : 0);
    }

    private void updateOrCreatePlayer(PlayerState playerState) {
        if (playerState == null || playerState.getPlayerId() == null) {
            return;
        }

        Entity playerEntity = networkPlayers.get(playerState.getPlayerId());

        if (playerEntity == null) {
            playerEntity = createNetworkPlayer(playerState);
            networkPlayers.put(playerState.getPlayerId(), playerEntity);

            if (playerState.getPlayerId().equals(NetworkManager.getInstance().getPlayerId())) {
                localPlayer = playerEntity;
                getGameScene().getViewport().bindToEntity(localPlayer, 512, 360);
            }
        }

        playerEntity.setX(playerState.getX());
        playerEntity.setY(playerState.getY());

        if (playerEntity.hasComponent(PlayerAnimationComponent.class)) {
            playerEntity.getComponent(PlayerAnimationComponent.class)
                    .setNetworkAnimation(playerState.getAnimationState());
        }

        if ("STUNNED".equals(playerState.getAnimationState()) || playerState.isStunned()) {
            playerEntity.setRotation(90);
        } else {
            playerEntity.setRotation(0);
        }
    }

    private Entity createNetworkPlayer(PlayerState playerState) {
        String characterId = playerState.getCharacterId();

        if (characterId == null || characterId.isBlank()) {
            characterId = "thief_01";
        }

        String imageName = characterId + ".png";

        return entityBuilder()
                .type(HeistType.PLAYER)
                .at(playerState.getX(), playerState.getY())
                .bbox(new HitBox(BoundingShape.box(PLAYER_HITBOX_SIZE, PLAYER_HITBOX_SIZE)))
                .with(new CollidableComponent(true))
                .with(new PlayerAnimationComponent(imageName))
                .zIndex(10)
                .buildAndAttach();
    }

    private void removeDisconnectedPlayers(GameStateMessage gameState, String localPlayerMap) {
        Map<String, Boolean> activePlayerIds = new HashMap<>();

        if (gameState.getPlayers() != null) {
            for (PlayerState playerState : gameState.getPlayers()) {
                if (playerState != null
                        && playerState.getPlayerId() != null
                        && safeEquals(localPlayerMap, playerState.getCurrentMap())) {
                    activePlayerIds.put(playerState.getPlayerId(), true);
                }
            }
        }

        networkPlayers.entrySet().removeIf(entry -> {
            if (!activePlayerIds.containsKey(entry.getKey())) {
                entry.getValue().removeFromWorld();
                return true;
            }

            return false;
        });
    }

    private void removeNetworkPlayer(String playerId) {
        if (playerId == null) {
            return;
        }

        Entity entity = networkPlayers.remove(playerId);

        if (entity != null) {
            entity.removeFromWorld();
        }
    }

    private void interactBegin() {
        PlayerState me = getLocalPlayerState();

        if (me != null && me.isCaptured()) {
            return;
        }

        if (!levelLoaded || latestGameState == null) {
            return;
        }

        if (NetworkManager.getInstance().getRoomCode() == null
                || NetworkManager.getInstance().getPlayerId() == null) {
            return;
        }

        String localMap = resolveLocalPlayerMap(latestGameState);

        if (isBetrayalEscapePhase()) {
            pickupDroppedMainLootIfNear();
            return;
        }

        if ("museum_1.tmx".equals(localMap)) {
            museum1GuardHeldLocally = true;
            ApiClient.distractGuard();
            return;
        }

        if ("museum_2.tmx".equals(localMap)) {
            if (me != null && isNearLaserButton(me)) {
                laserButtonHeldLocally = true;
                ApiClient.holdLaserButton();
            } else {
                beginLootHoldCollection();
            }
        }
    }

    private void interactEnd() {
        PlayerState me = getLocalPlayerState();

        if (me != null && me.isCaptured()) {
            return;
        }

        if (latestGameState == null) {
            return;
        }

        String localMap = resolveLocalPlayerMap(latestGameState);

        if ("museum_1.tmx".equals(localMap)) {
            if (museum1GuardHeldLocally) {
                museum1GuardHeldLocally = false;
                ApiClient.releaseGuard();
            }

            return;
        }

        if ("museum_2.tmx".equals(localMap)) {
            if (laserButtonHeldLocally) {
                laserButtonHeldLocally = false;
                ApiClient.releaseLaserButton();
            } else {
                cancelLootHoldCollection();
            }
        }
    }

    private boolean isBetrayalEscapePhase() {
        return latestGameState != null
                && "BETRAYAL_ESCAPE".equals(latestGameState.getPhase());
    }

    private void attackNearestPlayer() {
        PlayerState me = getLocalPlayerState();

        if (me != null && me.isCaptured()) {
            return;
        }

        if (!isBetrayalEscapePhase()) {
            return;
        }

        if (me == null || latestGameState == null || latestGameState.getPlayers() == null) {
            return;
        }

        PlayerState nearestTarget = null;
        double nearestDistance = Double.MAX_VALUE;

        for (PlayerState other : latestGameState.getPlayers()) {
            if (other == null || other.getPlayerId() == null) {
                continue;
            }

            if (other.getPlayerId().equals(me.getPlayerId())) {
                continue;
            }

            if (!safeEquals(me.getCurrentMap(), other.getCurrentMap())) {
                continue;
            }

            if (other.isEscaped() || other.isStunned() || other.isCaptured()) {
                continue;
            }

            double distance = distance(me.getX(), me.getY(), other.getX(), other.getY());

            if (distance <= BETRAYAL_ATTACK_CLIENT_RANGE && distance < nearestDistance) {
                nearestDistance = distance;
                nearestTarget = other;
            }
        }

        if (nearestTarget != null) {
            ApiClient.attackPlayer(nearestTarget.getPlayerId());
        } else {
            System.out.println("No nearby player to attack.");
        }
    }

    private void pickupDroppedMainLootIfNear() {
        if (!isBetrayalEscapePhase()) {
            return;
        }

        PlayerState me = getLocalPlayerState();

        if (me == null || me.isCaptured() || latestGameState == null || latestGameState.getLoot() == null) {
            return;
        }

        LootState loot = latestGameState.getLoot();

        if (loot.isCarried()) {
            return;
        }

        if (!safeEquals(me.getCurrentMap(), loot.getCurrentMap())) {
            return;
        }

        double distance = distance(me.getX(), me.getY(), loot.getX(), loot.getY());

        if (distance <= DROPPED_LOOT_CLIENT_RANGE) {
            ApiClient.pickupDroppedLoot();
        } else {
            System.out.println("Dropped loot is too far to pick up.");
        }
    }

    private boolean isNearLaserButton(PlayerState player) {
        double buttonCenterX = LASER_BUTTON_X + (LASER_BUTTON_W / 2.0);
        double buttonCenterY = LASER_BUTTON_Y + (LASER_BUTTON_H / 2.0);

        return distance(player.getX(), player.getY(), buttonCenterX, buttonCenterY) <= LASER_BUTTON_CLIENT_RANGE;
    }

    private void beginLootHoldCollection() {
        if (lootHoldActive) {
            return;
        }

        PlayerState me = getLocalPlayerState();

        if (me == null || me.isCaptured() || latestGameState == null || latestGameState.getLootItems() == null) {
            return;
        }

        LootItemState nearestLoot = findNearestLootInRange(me);

        if (nearestLoot == null) {
            System.out.println("No loot nearby to collect.");
            return;
        }

        if ("painting_06".equals(nearestLoot.getLootItemId())) {
            long collectedCount = latestGameState.getLootItems().stream().filter(LootItemState::isCollected).count();
            if (collectedCount < 11) {
                System.out.println("Cannot collect Mona Zika yet.");
                return;
            }
        }

        pendingLootItem = nearestLoot;
        lootHoldActive = true;

        showLootHoldLoader(nearestLoot);

        lootHoldTimer = new PauseTransition(Duration.seconds(1));

        lootHoldTimer.setOnFinished(event -> {
            if (!lootHoldActive || pendingLootItem == null) {
                return;
            }

            ApiClient.collectLootItem(pendingLootItem.getLootItemId());

            hideLootHoldLoader();

            pendingLootItem = null;
            lootHoldActive = false;
            lootHoldTimer = null;
        });

        lootHoldTimer.play();
    }

    private LootItemState findNearestLootInRange(PlayerState me) {
        LootItemState nearestLoot = null;
        double nearestDistance = Double.MAX_VALUE;

        for (LootItemState lootItem : latestGameState.getLootItems()) {
            if (lootItem == null || lootItem.isCollected()) {
                continue;
            }

            double currentDistance = distance(
                    me.getX(),
                    me.getY(),
                    lootItem.getX(),
                    lootItem.getY()
            );

            if (currentDistance <= LOOT_CLIENT_RANGE && currentDistance < nearestDistance) {
                nearestDistance = currentDistance;
                nearestLoot = lootItem;
            }
        }

        return nearestLoot;
    }

    private void cancelLootHoldCollection() {
        if (!lootHoldActive) {
            return;
        }

        if (lootHoldTimer != null) {
            lootHoldTimer.stop();
            lootHoldTimer = null;
        }

        pendingLootItem = null;
        lootHoldActive = false;

        hideLootHoldLoader();
    }

    private void cancelLootHoldCollectionSilently() {
        if (lootHoldTimer != null) {
            lootHoldTimer.stop();
            lootHoldTimer = null;
        }

        pendingLootItem = null;
        lootHoldActive = false;
    }

    private void showLootHoldLoader(LootItemState lootItem) {
        if (lootHoldBox == null || lootHoldText == null) {
            return;
        }

        String lootName = lootItem.getName() == null
                ? lootItem.getLootItemId()
                : lootItem.getName();

        lootHoldText.setText("Collecting " + lootName + "...");
        lootHoldBox.setVisible(true);
    }

    private void hideLootHoldLoader() {
        if (lootHoldBox != null) {
            lootHoldBox.setVisible(false);
        }
    }

    private double distance(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;

        return Math.sqrt((dx * dx) + (dy * dy));
    }

    private void updateLootCounter(GameStateMessage gameState) {
        if (lootCounterText == null || gameState == null || gameState.getLootItems() == null) {
            return;
        }

        int totalLoot = gameState.getLootItems().size();

        long collectedLoot = gameState.getLootItems()
                .stream()
                .filter(LootItemState::isCollected)
                .count();

        if (collectedLoot == totalLoot && totalLoot > 0) {
            lootCounterText.setFill(Color.RED);
            lootCounterText.setText("Loot: " + collectedLoot + " / " + totalLoot + "  ALARM");
        } else {
            lootCounterText.setFill(Color.GOLD);
            lootCounterText.setText("Loot: " + collectedLoot + " / " + totalLoot);
        }
    }

    private void updateCapturedOverlay() {
        PlayerState me = getLocalPlayerState();

        if (me == null || !me.isCaptured()) {
            if (capturedOverlayBox != null) {
                capturedOverlayBox.setVisible(false);
            }

            return;
        }

        if (capturedOverlayBox == null) {
            capturedText = new Text("CAPTURED\nSpectating another thief...");
            capturedText.setFont(Font.font("Courier New", FontWeight.BOLD, 48));
            capturedText.setFill(Color.RED);
            capturedText.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            capturedText.setEffect(new javafx.scene.effect.DropShadow(10, Color.BLACK));

            Button quitBtn = new Button("RETURN TO LOBBY");
            quitBtn.setStyle("-fx-background-color: #aa0000; -fx-text-fill: white; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 10px;");
            quitBtn.setOnAction(e -> quitToMenu());

            capturedOverlayBox = new VBox(20, capturedText, quitBtn);
            capturedOverlayBox.setAlignment(Pos.CENTER);
            capturedOverlayBox.setStyle("-fx-background-color: rgba(0, 0, 0, 0.55); -fx-padding: 30px; -fx-background-radius: 12px;");
            capturedOverlayBox.setTranslateX(WINDOW_WIDTH / 2.0 - 240);
            capturedOverlayBox.setTranslateY(80);
            capturedOverlayBox.setPrefWidth(480);

            addUINode(capturedOverlayBox);
        }

        capturedOverlayBox.setVisible(true);
    }

    private void updateSpectatorCameraIfCaptured() {
        PlayerState me = getLocalPlayerState();

        if (me == null || !me.isCaptured()) {
            return;
        }

        Entity spectatedEntity = findSpectatablePlayerEntity();

        if (spectatedEntity != null) {
            getGameScene().getViewport().unbind();
            getGameScene().getViewport().bindToEntity(spectatedEntity, 512, 360);
        }
    }

    private Entity findSpectatablePlayerEntity() {
        if (latestGameState == null || latestGameState.getPlayers() == null) {
            return null;
        }

        String myId = NetworkManager.getInstance().getPlayerId();

        for (PlayerState player : latestGameState.getPlayers()) {
            if (player == null || player.getPlayerId() == null) {
                continue;
            }

            if (player.getPlayerId().equals(myId)) {
                continue;
            }

            if (player.isCaptured() || player.isEscaped()) {
                continue;
            }

            Entity entity = networkPlayers.get(player.getPlayerId());

            if (entity != null) {
                return entity;
            }
        }

        return null;
    }

    private void showGameOverMessage(GameStateMessage gameState) {
        getGameScene().clearUINodes();

        Rectangle overlay = new Rectangle(WINDOW_WIDTH, WINDOW_HEIGHT, Color.color(0, 0, 0, 0.85));

        VBox gameOverBox = new VBox(20);
        gameOverBox.setTranslateX(WINDOW_WIDTH / 2.0 - 200);
        gameOverBox.setTranslateY(WINDOW_HEIGHT / 2.0 - 100);
        gameOverBox.setAlignment(Pos.CENTER);
        gameOverBox.setPrefWidth(400);

        Text title = new Text("G A M E   O V E R");
        title.setFont(Font.font("Courier New", FontWeight.BOLD, 48));
        title.setFill(Color.RED);
        title.setEffect(new javafx.scene.effect.DropShadow(10, Color.DARKRED));

        String reason = gameState.getFailureReason();
        String myId = NetworkManager.getInstance().getPlayerId();

        if (gameState.getWinnerPlayerId() != null) {
            if (gameState.getWinnerPlayerId().equals(myId)) {
                reason = "YOU ESCAPED WITH THE LOOT!";
            } else if (reason == null || reason.isBlank()) {
                reason = "You were left behind!";
            }
        } else if (reason == null || reason.isBlank()) {
            reason = "The mission failed.";
        }

        Text reasonText = new Text(reason);
        reasonText.setFont(Font.font("Courier New", FontWeight.BOLD, 18));
        reasonText.setFill(Color.WHITE);
        reasonText.setWrappingWidth(380);
        reasonText.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Button quitBtn = new Button("RETURN TO LOBBY");
        quitBtn.setStyle("-fx-background-color: #aa0000; -fx-text-fill: white; -fx-font-family: 'Courier New'; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 10px;");
        quitBtn.setOnAction(e -> quitToMenu());

        gameOverBox.getChildren().addAll(title, reasonText, quitBtn);

        addUINode(overlay);
        addUINode(gameOverBox);
    }

    @Override
    protected void initInput() {
        getInput().addAction(new UserAction("Advance Cutscene") {
            @Override
            protected void onActionBegin() {
                if (inCutscene && activeCutscene != null) {
                    activeCutscene.advance();
                }
            }
        }, KeyCode.ENTER);

        getInput().addAction(new UserAction("Move Up") {
            @Override
            protected void onActionBegin() {
                if (inCutscene) {
                    return;
                }

                upPressed = true;
                sendMovementInput();
            }

            @Override
            protected void onAction() {
                if (inCutscene) {
                    return;
                }

                sendMovementInput();
            }

            @Override
            protected void onActionEnd() {
                if (inCutscene) {
                    return;
                }

                upPressed = false;
                sendMovementInput();
            }
        }, KeyCode.W);

        getInput().addAction(new UserAction("Move Down") {
            @Override
            protected void onActionBegin() {
                if (inCutscene) {
                    return;
                }

                downPressed = true;
                sendMovementInput();
            }

            @Override
            protected void onAction() {
                if (inCutscene) {
                    return;
                }

                sendMovementInput();
            }

            @Override
            protected void onActionEnd() {
                if (inCutscene) {
                    return;
                }

                downPressed = false;
                sendMovementInput();
            }
        }, KeyCode.S);

        getInput().addAction(new UserAction("Move Left") {
            @Override
            protected void onActionBegin() {
                if (inCutscene) {
                    return;
                }

                leftPressed = true;
                sendMovementInput();
            }

            @Override
            protected void onAction() {
                if (inCutscene) {
                    return;
                }

                sendMovementInput();
            }

            @Override
            protected void onActionEnd() {
                if (inCutscene) {
                    return;
                }

                leftPressed = false;
                sendMovementInput();
            }
        }, KeyCode.A);

        getInput().addAction(new UserAction("Move Right") {
            @Override
            protected void onActionBegin() {
                if (inCutscene) {
                    return;
                }

                rightPressed = true;
                sendMovementInput();
            }

            @Override
            protected void onAction() {
                if (inCutscene) {
                    return;
                }

                sendMovementInput();
            }

            @Override
            protected void onActionEnd() {
                if (inCutscene) {
                    return;
                }

                rightPressed = false;
                sendMovementInput();
            }
        }, KeyCode.D);

        getInput().addAction(new UserAction("Interact") {
            @Override
            protected void onActionBegin() {
                if (inCutscene) {
                    return;
                }

                interactBegin();
            }

            @Override
            protected void onActionEnd() {
                if (inCutscene) {
                    return;
                }

                interactEnd();
            }
        }, KeyCode.E);

        getInput().addAction(new UserAction("Attack Player") {
            @Override
            protected void onActionBegin() {
                if (inCutscene) {
                    return;
                }

                attackNearestPlayer();
            }
        }, KeyCode.SPACE);

        getInput().addAction(new UserAction("Drop Banana Trap") {
            @Override
            protected void onActionBegin() {
                if (inCutscene) {
                    return;
                }

                PlayerState me = getLocalPlayerState();

                if (me != null && me.isCaptured()) {
                    return;
                }

                if (isBetrayalEscapePhase()) {
                    ApiClient.dropBananaTrap();
                }
            }
        }, KeyCode.Q);
    }

    private void sendMovementInput() {
        PlayerState me = getLocalPlayerState();

        if (me != null && me.isCaptured()) {
            return;
        }

        if (!levelLoaded) {
            return;
        }

        if (NetworkManager.getInstance().getRoomCode() == null
                || NetworkManager.getInstance().getPlayerId() == null) {
            return;
        }

        long now = System.currentTimeMillis();

        if (now - lastMovementSentAt < MOVEMENT_SEND_INTERVAL_MS) {
            return;
        }

        lastMovementSentAt = now;

        WebSocketClient.getInstance().sendInput(
                upPressed,
                downPressed,
                leftPressed,
                rightPressed
        );
    }

    private void resetMovementFlags() {
        upPressed = false;
        downPressed = false;
        leftPressed = false;
        rightPressed = false;
    }

    private boolean safeEquals(String first, String second) {
        if (first == null) {
            return second == null;
        }

        return first.equals(second);
    }

    private void setupHUD() {
        interactPromptText = new Text();
        interactPromptText.setFont(Font.font("Courier New", FontWeight.BOLD, 20));
        interactPromptText.setFill(Color.GOLD);
        interactPromptText.setEffect(new javafx.scene.effect.DropShadow(4, Color.BLACK));

        interactPromptBox = new VBox(interactPromptText);
        interactPromptBox.setStyle("-fx-background-color: rgba(0, 0, 0, 0.7); -fx-padding: 10px; -fx-background-radius: 5px;");
        interactPromptBox.setVisible(false);
        interactPromptBox.setPrefWidth(300);
        interactPromptBox.setAlignment(Pos.CENTER);

        addUINode(interactPromptBox);

        lootCounterText = new Text("Loot: 0 / 12");
        lootCounterText.setFont(Font.font("Courier New", FontWeight.BOLD, 22));
        lootCounterText.setFill(Color.GOLD);
        lootCounterText.setEffect(new javafx.scene.effect.DropShadow(4, Color.BLACK));

        VBox lootCounterBox = new VBox(lootCounterText);
        lootCounterBox.setStyle("-fx-background-color: rgba(0, 0, 0, 0.70); -fx-padding: 10px; -fx-background-radius: 6px;");
        lootCounterBox.setTranslateX(20);
        lootCounterBox.setTranslateY(20);

        addUINode(lootCounterBox);

        controlsText = new Text(
                "WASD: Move\n" +
                        "E: Interact / Hold to Loot\n" +
                        "SPACE: Attack\n" +
                        "Q: Banana Trap"
        );
        controlsText.setFont(Font.font("Courier New", FontWeight.BOLD, 15));
        controlsText.setFill(Color.LIGHTGREEN);
        controlsText.setEffect(new javafx.scene.effect.DropShadow(3, Color.BLACK));

        VBox controlsBox = new VBox(controlsText);
        controlsBox.setStyle("-fx-background-color: rgba(0, 0, 0, 0.65); -fx-padding: 10px; -fx-background-radius: 6px;");
        controlsBox.setTranslateX(20);
        controlsBox.setTranslateY(70);

        addUINode(controlsBox);

        lootHoldIndicator = new ProgressIndicator();
        lootHoldIndicator.setPrefSize(70, 70);
        lootHoldIndicator.setProgress(-1);

        lootHoldText = new Text("Collecting...");
        lootHoldText.setFont(Font.font("Courier New", FontWeight.BOLD, 18));
        lootHoldText.setFill(Color.GOLD);
        lootHoldText.setEffect(new javafx.scene.effect.DropShadow(4, Color.BLACK));

        lootHoldBox = new VBox(10, lootHoldIndicator, lootHoldText);
        lootHoldBox.setAlignment(Pos.CENTER);
        lootHoldBox.setStyle("-fx-background-color: rgba(0, 0, 0, 0.78); -fx-padding: 18px; -fx-background-radius: 10px;");
        lootHoldBox.setTranslateX(WINDOW_WIDTH / 2.0 - 120);
        lootHoldBox.setTranslateY(WINDOW_HEIGHT / 2.0 - 80);
        lootHoldBox.setVisible(false);

        addUINode(lootHoldBox);

        if (latestGameState != null) {
            updateLootCounter(latestGameState);
        }
    }

    @Override
    protected void onUpdate(double tpf) {
        checkInteractPrompt();

        if (interactPromptBox != null && interactPromptBox.isVisible()) {
            interactPromptBox.setTranslateX(WINDOW_WIDTH / 2.0 - 150);
            interactPromptBox.setTranslateY(WINDOW_HEIGHT - 100);
        }
    }

    private void checkInteractPrompt() {
        if (!levelLoaded || interactPromptBox == null) {
            return;
        }

        PlayerState me = getLocalPlayerState();

        if (me == null || latestGameState == null || me.isCaptured()) {
            interactPromptBox.setVisible(false);
            return;
        }

        boolean canInteract = false;
        String promptMsg = "";

        if (isBetrayalEscapePhase()) {
            LootState loot = latestGameState.getLoot();

            if (loot != null && !loot.isCarried() && safeEquals(me.getCurrentMap(), loot.getCurrentMap())
                    && distance(me.getX(), me.getY(), loot.getX(), loot.getY()) <= DROPPED_LOOT_CLIENT_RANGE) {
                canInteract = true;
                promptMsg = "[E] Pick up money bag";
                interactPromptText.setFill(Color.GOLD);
            } else {
                canInteract = true;
                promptMsg = "[SPACE] Attack   [Q] Banana";
                interactPromptText.setFill(Color.LIGHTGREEN);
            }
        } else if ("museum_1.tmx".equals(me.getCurrentMap())) {
            canInteract = false;
        } else if ("museum_2.tmx".equals(me.getCurrentMap())) {
            if (!latestGameState.isVaultLaserDisabled() && isNearLaserButton(me)) {
                canInteract = true;
                promptMsg = "Hold [E] to disable laser";
                interactPromptText.setFill(Color.DODGERBLUE);
            } else if (latestGameState.getLootItems() != null) {
                for (LootItemState lootItem : latestGameState.getLootItems()) {
                    if (!lootItem.isCollected()
                            && distance(me.getX(), me.getY(), lootItem.getX(), lootItem.getY()) <= LOOT_CLIENT_RANGE) {
                        canInteract = true;

                        long collectedCount = latestGameState.getLootItems().stream().filter(LootItemState::isCollected).count();
                        if ("painting_06".equals(lootItem.getLootItemId()) && collectedCount < 11) {
                            promptMsg = "Collect other 11 loots first!";
                            interactPromptText.setFill(Color.RED);
                        } else {
                            promptMsg = "[E] " + (lootItem.getName() != null ? lootItem.getName() : "Loot");
                            interactPromptText.setFill(Color.GOLD);
                        }
                        break;
                    }
                }
            }
        }

        if (canInteract) {
            interactPromptText.setText(promptMsg);
            interactPromptBox.setVisible(true);
        } else {
            interactPromptBox.setVisible(false);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}