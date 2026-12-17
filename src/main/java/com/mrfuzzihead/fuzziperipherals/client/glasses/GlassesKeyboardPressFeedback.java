package com.mrfuzzihead.fuzziperipherals.client.glasses;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;

/**
 * Short-lived local pressed feedback for keyboard button activation. It guarantees a minimum visible flash for quick
 * taps and keeps the pressed state while an activation key remains physically held.
 */
public final class GlassesKeyboardPressFeedback {

    private GlassesWidgetFocus focus;
    private int keyCode = -1;
    private int remainingTicks;

    public void press(GlassesWidgetFocus target, int activationKeyCode, int minimumTicks) {
        if (target == null) {
            clear();
            return;
        }
        focus = target;
        keyCode = activationKeyCode;
        remainingTicks = Math.max(1, minimumTicks);
    }

    public GlassesWidgetFocus current() {
        return focus;
    }

    public int getKeyCode() {
        return keyCode;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public void tick(boolean keyStillDown) {
        if (focus == null) {
            return;
        }
        if (remainingTicks > 0) {
            remainingTicks--;
        }
        if (remainingTicks <= 0 && !keyStillDown) {
            clear();
        }
    }

    public void clear() {
        focus = null;
        keyCode = -1;
        remainingTicks = 0;
    }
}
