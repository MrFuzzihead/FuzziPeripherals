package com.mrfuzzihead.fuzziperipherals.client.glasses;

import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureConfigMessage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client capture configuration. */
@SideOnly(Side.CLIENT)
public final class ClientGlassesCaptureState {

    public static volatile int background = 0x2A00FF00;
    public static volatile boolean keyRepeat;
    public static volatile int dragThreshold = 4;
    public static volatile int dragPeriod = 2;
    public static volatile boolean stopped;
    public static volatile boolean hudVisible = true;

    private ClientGlassesCaptureState() {}

    static void resetForTest() {
        background = 0x2A00FF00;
        keyRepeat = false;
        dragThreshold = 4;
        dragPeriod = 2;
        stopped = false;
        hudVisible = true;
    }

    public static void apply(GlassesCaptureConfigMessage message) {
        switch (message.getType()) {
            case GlassesCaptureConfigMessage.BACKGROUND:
                background = message.getValue();
                break;
            case GlassesCaptureConfigMessage.KEY_REPEAT:
                keyRepeat = message.getValue() != 0;
                break;
            case GlassesCaptureConfigMessage.DRAG:
                dragThreshold = Math.max(0, message.getValue());
                dragPeriod = Math.max(0, message.getValue2());
                break;
            case GlassesCaptureConfigMessage.HUD:
                hudVisible = message.getValue() != 0;
                break;
            case GlassesCaptureConfigMessage.STOP:
                stopped = true;
                break;
            default:
                break;
        }
    }
}
