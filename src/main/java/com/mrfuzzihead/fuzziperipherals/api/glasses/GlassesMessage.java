package com.mrfuzzihead.fuzziperipherals.api.glasses;

/**
 * Immutable passive HUD message. Messages live in a host-level queue, not as surface objects, so they never consume the
 * drawable object cap or participate in hit-testing.
 */
public final class GlassesMessage {

    public final int id;
    public final String text;
    public final int color;
    public final float alpha;
    public final int createdTick;

    public GlassesMessage(int id, String text, int color, float alpha, int createdTick) {
        this.id = id;
        this.text = text == null ? "" : text;
        this.color = color & 0xFFFFFF;
        this.alpha = clampAlpha(alpha);
        this.createdTick = createdTick;
    }

    private static float clampAlpha(float alpha) {
        if (Float.isNaN(alpha)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, alpha));
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GlassesMessage)) {
            return false;
        }
        GlassesMessage message = (GlassesMessage) other;
        return id == message.id && createdTick == message.createdTick
            && color == message.color
            && Float.compare(alpha, message.alpha) == 0
            && text.equals(message.text);
    }

    @Override
    public int hashCode() {
        int result = id;
        result = 31 * result + text.hashCode();
        result = 31 * result + color;
        result = 31 * result + Float.floatToIntBits(alpha);
        result = 31 * result + createdTick;
        return result;
    }

    @Override
    public String toString() {
        return "GlassesMessage{id=" + id
            + ", text='"
            + text
            + "', color="
            + color
            + ", alpha="
            + alpha
            + ", createdTick="
            + createdTick
            + '}';
    }
}
