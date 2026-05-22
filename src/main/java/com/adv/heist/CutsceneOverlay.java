package com.adv.heist;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.time.TimerAction;
import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.net.URL;
import java.util.List;

public class CutsceneOverlay extends StackPane {

    private MediaPlayer mediaPlayer;
    private MediaView mediaView;
    private final Text dialogueText;
    private final Text promptText;

    private final List<String> dialogueLines;
    private int currentLineIndex = 0;

    private String currentLine = "";
    private int charIndex = 0;
    private boolean isTyping = false;
    private boolean isFinished = false;

    private TimerAction typeTimer;
    private final Runnable onComplete;

    // Upgraded to AudioClip for perfect, instant WAV looping
    private AudioClip typeAudio;
    private Rectangle fadeCurtain;
    private FadeTransition loopFade;

    // Loading State Variables
    private VBox loadingScreen;
    private boolean isMediaReady = false;
    private boolean startRequested = false;

    public CutsceneOverlay(String videoFileName, List<String> dialogueLines, Runnable onComplete) {
        this.dialogueLines = dialogueLines;
        this.onComplete = onComplete;

        // 1. Black Background
        Rectangle bg = new Rectangle(1024, 720, Color.BLACK);
        this.getChildren().add(bg);

        // Audio Setup (Now expects a WAV file and uses AudioClip)
        try {
            URL audioUrl = getClass().getResource("/assets/sounds/typewriter.wav");
            if (audioUrl != null) {
                typeAudio = new AudioClip(audioUrl.toExternalForm());
                typeAudio.setCycleCount(AudioClip.INDEFINITE);
            }
        } catch (Exception e) {
            System.err.println("Audio Error: Could not load typewriter.wav");
        }

        // 2. Video Setup
        mediaView = new MediaView();
        mediaView.setFitWidth(1024);
        mediaView.setFitHeight(720);

        try {
            URL mediaUrl = getClass().getResource("/assets/videos/" + videoFileName);
            if (mediaUrl != null) {
                Media media = new Media(mediaUrl.toExternalForm());
                mediaPlayer = new MediaPlayer(media);

                // Wait safely for the video to load into memory
                mediaPlayer.setOnReady(() -> {
                    isMediaReady = true;
                    if (startRequested) {
                        executeSafeStart();
                    }
                });

                mediaPlayer.setOnEndOfMedia(() -> {
                    if (isFinished || mediaPlayer == null) return;

                    loopFade = new FadeTransition(Duration.seconds(0.8), mediaView);
                    loopFade.setFromValue(1.0);
                    loopFade.setToValue(0.0);
                    loopFade.setOnFinished(e -> {
                        if (isFinished || mediaPlayer == null) return;

                        mediaPlayer.seek(Duration.ZERO);
                        mediaPlayer.play();

                        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.8), mediaView);
                        fadeIn.setFromValue(0.0);
                        fadeIn.setToValue(1.0);
                        fadeIn.play();
                    });
                    loopFade.play();
                });

                mediaPlayer.setOnError(() -> {
                    System.err.println("Video Error: " + mediaPlayer.getError());
                    isMediaReady = true; // Force ready so game doesn't soft-lock
                    if (startRequested) {
                        executeSafeStart();
                    }
                });

                mediaView.setMediaPlayer(mediaPlayer);
            } else {
                isMediaReady = true; // No video found, allow start anyway
            }
        } catch (Exception e) {
            System.err.println("Video Initialization Error: " + e.getMessage());
            isMediaReady = true;
        }
        this.getChildren().add(mediaView);

        // 3. Dialogue Box Setup
        VBox dialogueBox = new VBox(10);
        dialogueBox.setAlignment(Pos.TOP_LEFT);
        dialogueBox.setStyle("-fx-background-color: rgba(0, 0, 0, 0.85); -fx-padding: 20px; -fx-border-color: #00ffcc; -fx-border-width: 2px; -fx-border-radius: 5px; -fx-background-radius: 5px;");
        dialogueBox.setMaxSize(800, 150);
        dialogueBox.setTranslateY(250);

        dialogueText = new Text();
        dialogueText.setFont(Font.font("Courier New", FontWeight.BOLD, 18));
        dialogueText.setFill(Color.WHITE);
        dialogueText.setWrappingWidth(760);

        promptText = new Text("Press [ENTER] to continue...");
        promptText.setFont(Font.font("Courier New", FontWeight.NORMAL, 14));
        promptText.setFill(Color.web("#00ffcc"));
        promptText.setVisible(false);

        dialogueBox.getChildren().addAll(dialogueText, promptText);
        this.getChildren().add(dialogueBox);

        // 4. Fade Curtain (For smooth transitions)
        fadeCurtain = new Rectangle(1024, 720, Color.BLACK);
        this.getChildren().add(fadeCurtain);

        // 5. Loading Screen (Topmost layer until ready)
        loadingScreen = new VBox(20);
        loadingScreen.setAlignment(Pos.CENTER);
        loadingScreen.setStyle("-fx-background-color: black;");

        ProgressIndicator spinner = new ProgressIndicator();
        Text loadingText = new Text("ESTABLISHING SECURE FEED...");
        loadingText.setFill(Color.LIME);
        loadingText.setFont(Font.font("Courier New", FontWeight.BOLD, 22));

        loadingScreen.getChildren().addAll(spinner, loadingText);
        this.getChildren().add(loadingScreen);
    }

    public void start() {
        startRequested = true;
        if (isMediaReady) {
            executeSafeStart();
        }
    }

    private void executeSafeStart() {
        // Remove the loading screen
        this.getChildren().remove(loadingScreen);

        if (mediaPlayer != null && mediaPlayer.getError() == null) {
            try { mediaPlayer.play(); } catch (Exception ignored) {}
        }

        // Fade in the scene
        FadeTransition ft = new FadeTransition(Duration.seconds(1.0), fadeCurtain);
        ft.setFromValue(1.0);
        ft.setToValue(0.0);
        ft.play();

        try { showNextLine(); } catch (Exception ignored) {}
    }

    public void advance() {
        if (isFinished || !isMediaReady) return;

        if (isTyping) {
            if (typeTimer != null) typeTimer.expire();
            dialogueText.setText(currentLine);
            isTyping = false;
            promptText.setVisible(true);
            stopTypingSound();
        } else {
            currentLineIndex++;
            if (currentLineIndex < dialogueLines.size()) {
                showNextLine();
            } else {
                finish();
            }
        }
    }

    private void showNextLine() {
        currentLine = dialogueLines.get(currentLineIndex);
        dialogueText.setText("");
        charIndex = 0;
        isTyping = true;
        promptText.setVisible(false);

        startTypingSound();

        typeTimer = FXGL.getGameTimer().runAtInterval(() -> {
            if (charIndex < currentLine.length()) {
                dialogueText.setText(dialogueText.getText() + currentLine.charAt(charIndex));
                charIndex++;
            } else {
                isTyping = false;
                promptText.setVisible(true);
                typeTimer.expire();
                stopTypingSound();
            }
        }, Duration.seconds(0.04));
    }

    private void startTypingSound() {
        if (typeAudio != null && !isFinished && !typeAudio.isPlaying()) {
            typeAudio.play();
        }
    }

    private void stopTypingSound() {
        if (typeAudio != null && typeAudio.isPlaying()) {
            typeAudio.stop();
        }
    }

    private void finish() {
        if (isFinished) return;
        isFinished = true;

        stopTypingSound();
        if (typeTimer != null) typeTimer.expire();

        if (loopFade != null) {
            loopFade.stop();
        }

        FadeTransition ft = new FadeTransition(Duration.seconds(1.0), fadeCurtain);
        ft.setFromValue(0.0);
        ft.setToValue(1.0);
        ft.setOnFinished(e -> {
            if (mediaPlayer != null) {
                try {
                    mediaPlayer.stop();
                    MediaPlayer temp = mediaPlayer;
                    mediaPlayer = null;
                    temp.dispose();
                } catch (Exception ignored) {}
            }
            if (typeAudio != null) {
                try {
                    typeAudio.stop();
                } catch (Exception ignored) {}
            }
            if (onComplete != null) onComplete.run();
        });
        ft.play();
    }
}