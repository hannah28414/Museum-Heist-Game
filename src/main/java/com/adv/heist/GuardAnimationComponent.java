package com.adv.heist;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.component.Component;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;

public class GuardAnimationComponent extends Component {

    private static final int FRAME_WIDTH = 32;
    private static final int FRAME_HEIGHT = 64;

    private static final int IDLE_ROW = 0;
    private static final int WALK_ROW = 1;

    private static final int IDLE_RIGHT_COL = 0;
    private static final int IDLE_UP_COL = 1;
    private static final int IDLE_LEFT_COL = 2;
    private static final int IDLE_DOWN_COL = 3;

    /*
     * Same 32x64 slicing structure as the thief sprites.
     */
    private static final int WALK_RIGHT_START_COL = 0;
    private static final int WALK_UP_START_COL = 6;
    private static final int WALK_LEFT_START_COL = 12;
    private static final int WALK_DOWN_START_COL = 18;

    private static final int WALK_FRAME_COUNT = 6;
    private static final double FRAME_TIME = 0.12;

    private ImageView imageView;
    private Circle statusDot;
    private Text label;

    private boolean moving = false;
    private boolean distractedOrCleared = false;

    private String direction = "DOWN";

    private int walkFrame = 0;
    private double frameTimer = 0.0;

    @Override
    public void onAdded() {
        Image spriteSheet = FXGL.image("guard_01.png");

        imageView = new ImageView(spriteSheet);
        imageView.setTranslateX(-1);
        imageView.setTranslateY(-34);

        statusDot = new Circle(6, Color.RED);
        statusDot.setTranslateX(10);
        statusDot.setTranslateY(-42);

        label = new Text("GUARD");
        label.setFont(javafx.scene.text.Font.font("Courier New", javafx.scene.text.FontWeight.BOLD, 12));
        label.setFill(Color.WHITE);
        label.setEffect(new javafx.scene.effect.DropShadow(3, Color.BLACK)); // Creates a hard black outline
        label.setTranslateX(-12);
        label.setTranslateY(-50);

        setIdleFrame();

        entity.getViewComponent().addChild(imageView);
        entity.getViewComponent().addChild(statusDot);
        entity.getViewComponent().addChild(label);
    }

    @Override
    public void onUpdate(double tpf) {
        if (imageView == null) {
            return;
        }

        if (!moving) {
            setIdleFrame();
            return;
        }

        frameTimer += tpf;

        if (frameTimer >= FRAME_TIME) {
            frameTimer = 0.0;
            walkFrame = (walkFrame + 1) % WALK_FRAME_COUNT;
            setWalkFrame();
        }
    }

    public void setMoving(boolean moving) {
        this.moving = moving;
    }

    public void setDirectionFromDelta(double dx, double dy) {
        if (Math.abs(dx) < 0.1 && Math.abs(dy) < 0.1) {
            moving = false;
            return;
        }

        moving = true;

        if (Math.abs(dx) > Math.abs(dy)) {
            direction = dx > 0 ? "RIGHT" : "LEFT";
        } else {
            direction = dy > 0 ? "DOWN" : "UP";
        }
    }

    /*
     * We keep this name because VaultApp already calls setCleared().
     * For museum_1 it means distracted.
     */
    public void setCleared(boolean value) {
        this.distractedOrCleared = value;

        if (statusDot != null) {
            statusDot.setFill(value ? Color.LIMEGREEN : Color.RED);
        }

        if (label != null) {
            label.setText(value ? "DISTRACTED" : "GUARD");
        }
    }

    private void setIdleFrame() {
        int idleColumn = switch (direction) {
            case "UP" -> IDLE_UP_COL;
            case "LEFT" -> IDLE_LEFT_COL;
            case "RIGHT" -> IDLE_RIGHT_COL;
            default -> IDLE_DOWN_COL;
        };

        setFrame(IDLE_ROW, idleColumn);
    }

    private void setWalkFrame() {
        int startColumn = switch (direction) {
            case "UP" -> WALK_UP_START_COL;
            case "LEFT" -> WALK_LEFT_START_COL;
            case "RIGHT" -> WALK_RIGHT_START_COL;
            default -> WALK_DOWN_START_COL;
        };

        setFrame(WALK_ROW, startColumn + walkFrame);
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