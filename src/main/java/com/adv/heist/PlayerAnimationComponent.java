package com.adv.heist;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.component.Component;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * Player sprite animation using manual 32x64 frame selection.
 *
 * Actual thief sprite sheet:
 * width  = 1792
 * height = 1280
 *
 * Correct frame size:
 * width  = 32
 * height = 64
 *
 * Therefore:
 * columns = 1792 / 32 = 56
 * rows    = 1280 / 64 = 20
 *
 * The previous 64x64 slicing showed two 32px character frames beside each other,
 * which caused the "two characters stuck together" issue.
 */
public class PlayerAnimationComponent extends Component {

    private static final int FRAME_WIDTH = 32;
    private static final int FRAME_HEIGHT = 64;

    private static final int IDLE_ROW = 0;
    private static final int WALK_ROW = 1;

    /*
     * Row 0 idle frames.
     */
    private static final int IDLE_RIGHT_COL = 0;
    private static final int IDLE_UP_COL = 1;
    private static final int IDLE_LEFT_COL = 2;
    private static final int IDLE_DOWN_COL = 3;

    /*
     * Row 1 walking frames.
     *
     * Based on the 32x64 slicing:
     * col 0-5   = walk left
     * col 6-11  = walk up
     * col 12-17 = walk right
     * col 18-23 = walk down
     */
    private static final int WALK_RIGHT_START = 0;
    private static final int WALK_UP_START = 6;
    private static final int WALK_LEFT_START = 12;
    private static final int WALK_DOWN_START = 18;

    private static final int WALK_FRAME_COUNT = 6;
    private static final double FRAME_TIME = 0.10;

    private final String textureName;

    private ImageView imageView;

    private String currentState = "IDLE";
    private String lastDirection = "DOWN";

    private int animationFrame = 0;
    private double frameTimer = 0.0;

    public PlayerAnimationComponent(String textureName) {
        if (textureName == null || textureName.isBlank()) {
            this.textureName = "thief_01.png";
        } else {
            this.textureName = textureName;
        }
    }

    @Override
    public void onAdded() {
        Image spriteSheet = FXGL.image(textureName);

        imageView = new ImageView(spriteSheet);

        setFrame(IDLE_ROW, IDLE_DOWN_COL);

        /*
         * Backend x/y is around a 30x30 hitbox.
         * Sprite frame is 32x64.
         *
         * X: center 32px sprite over 30px hitbox => around -1.
         * Y: place character feet near bottom of hitbox.
         */
        imageView.setTranslateX(-1);
        imageView.setTranslateY(-34);

        entity.getViewComponent().addChild(imageView);
    }

    @Override
    public void onUpdate(double tpf) {
        if (imageView == null) {
            return;
        }

        if (!isWalkingState(currentState)) {
            showIdleFrame();
            return;
        }

        frameTimer += tpf;

        if (frameTimer >= FRAME_TIME) {
            frameTimer = 0.0;
            animationFrame = (animationFrame + 1) % WALK_FRAME_COUNT;
            showWalkingFrame();
        }
    }

    public void setNetworkAnimation(String state) {
        String safeState = state == null ? "IDLE" : state;

        if (!safeState.equals(currentState)) {
            currentState = safeState;
            animationFrame = 0;
            frameTimer = 0.0;

            updateLastDirectionFromState(safeState);

            if (isWalkingState(safeState)) {
                showWalkingFrame();
            } else {
                showIdleFrame();
            }
        }
    }

    private boolean isWalkingState(String state) {
        return "WALK_UP".equals(state)
                || "WALK_DOWN".equals(state)
                || "WALK_LEFT".equals(state)
                || "WALK_RIGHT".equals(state);
    }

    private void updateLastDirectionFromState(String state) {
        switch (state) {
            case "WALK_UP" -> lastDirection = "UP";
            case "WALK_DOWN" -> lastDirection = "DOWN";
            case "WALK_LEFT" -> lastDirection = "LEFT";
            case "WALK_RIGHT" -> lastDirection = "RIGHT";
            default -> {
                // keep last direction while idle
            }
        }
    }

    private void showWalkingFrame() {
        int startColumn = switch (currentState) {
            case "WALK_UP" -> WALK_UP_START;
            case "WALK_DOWN" -> WALK_DOWN_START;
            case "WALK_LEFT" -> WALK_LEFT_START;
            case "WALK_RIGHT" -> WALK_RIGHT_START;
            default -> WALK_DOWN_START;
        };

        setFrame(WALK_ROW, startColumn + animationFrame);
    }

    private void showIdleFrame() {
        int idleColumn = switch (lastDirection) {
            case "UP" -> IDLE_UP_COL;
            case "LEFT" -> IDLE_LEFT_COL;
            case "RIGHT" -> IDLE_RIGHT_COL;
            default -> IDLE_DOWN_COL;
        };

        setFrame(IDLE_ROW, idleColumn);
    }

    private void setFrame(int row, int column) {
        if (imageView == null) {
            return;
        }

        imageView.setViewport(
                new Rectangle2D(
                        column * FRAME_WIDTH,
                        row * FRAME_HEIGHT,
                        FRAME_WIDTH,
                        FRAME_HEIGHT
                )
        );
    }
}