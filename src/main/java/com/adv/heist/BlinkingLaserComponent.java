package com.adv.heist;

import com.almasb.fxgl.entity.component.Component;
import com.almasb.fxgl.time.LocalTimer;
import javafx.util.Duration;

import static com.almasb.fxgl.dsl.FXGL.newLocalTimer;

public class BlinkingLaserComponent extends Component {
    private LocalTimer timer;
    private boolean isOn = true;
    private boolean disabledByButton = false;

    @Override
    public void onAdded() {
        timer = newLocalTimer();
        timer.capture();
    }

    public void setDisabledByButton(boolean disabled) {
        this.disabledByButton = disabled;

        if (disabled) {
            // Just hide it visually. Backend handles the actual logic.
            entity.setVisible(false);
        } else {
            // Restore its normal blinking state
            entity.setVisible(isOn);
        }
    }

    @Override
    public void onUpdate(double tpf) {
        if (disabledByButton) {
            return;
        }

        if (timer.elapsed(Duration.seconds(1.0))) {
            isOn = !isOn;
            entity.setVisible(isOn);
            timer.capture();
        }
    }
}