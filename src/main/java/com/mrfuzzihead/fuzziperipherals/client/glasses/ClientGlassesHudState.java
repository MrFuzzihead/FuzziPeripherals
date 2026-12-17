package com.mrfuzzihead.fuzziperipherals.client.glasses;

import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client passive HUD configuration for one terminal. Independent of the capture HUD toggle. */
@SideOnly(Side.CLIENT)
public final class ClientGlassesHudState {

    private static long terminalId;
    private static long activeTerminal;
    private static int background;
    private static float backgroundAlpha;
    private static boolean visible;

    private ClientGlassesHudState() {}

    public static synchronized void apply(GlassesHudConfigMessage message) {
        if (message == null || message.getTerminalId() <= 0L) {
            return;
        }
        if ((activeTerminal != 0L && activeTerminal != message.getTerminalId())
            || (terminalId != 0L && terminalId != message.getTerminalId())) {
            return;
        }
        terminalId = message.getTerminalId();
        if (message.getType() == GlassesHudConfigMessage.BACKGROUND) {
            background = message.getColor() & 0xFFFFFF;
            backgroundAlpha = Math.max(0, Math.min(255, message.getAlpha())) / 255.0F;
        } else if (message.getType() == GlassesHudConfigMessage.VISIBLE) {
            visible = message.getValue() != 0;
        }
    }

    public static synchronized void setActiveTerminal(long activeTerminalId) {
        if (activeTerminal != activeTerminalId) {
            reset();
            activeTerminal = activeTerminalId;
        }
    }

    public static synchronized long getTerminalId() {
        return terminalId;
    }

    public static synchronized int getBackground() {
        return background;
    }

    public static synchronized float getBackgroundAlpha() {
        return backgroundAlpha;
    }

    public static synchronized boolean isVisible() {
        return visible;
    }

    public static synchronized void clear(long clearedTerminalId) {
        if (clearedTerminalId <= 0L || terminalId == 0L || terminalId == clearedTerminalId) {
            reset();
        }
    }

    public static synchronized void clearAll() {
        reset();
    }

    static synchronized void resetForTest() {
        reset();
    }

    private static void reset() {
        terminalId = 0L;
        activeTerminal = 0L;
        background = 0;
        backgroundAlpha = 0.0F;
        visible = false;
    }
}
