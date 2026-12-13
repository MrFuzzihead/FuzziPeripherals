package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionRequestMessage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-side resolution reply state. Requests are deferred to the client tick. */
@SideOnly(Side.CLIENT)
public final class ClientGlassesResolutionState {

    private static volatile long requestedTerminal;
    private static volatile int requestedSequence;
    private static long lastTerminal;
    private static int lastWidth;
    private static int lastHeight;
    private static int cooldown;

    private ClientGlassesResolutionState() {}

    public static void acceptRequest(GlassesResolutionRequestMessage message) {
        if (message == null || message.getTerminalId() <= 0L) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || GlassesSlots.terminalId(minecraft.thePlayer) != message.getTerminalId()) {
            return;
        }
        requestedTerminal = message.getTerminalId();
        requestedSequence = message.getSequence();
    }

    public static void tick(long terminalId) {
        if (terminalId <= 0L) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || minecraft.displayWidth <= 0 || minecraft.displayHeight <= 0) {
            return;
        }
        ScaledResolution resolution = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
        int width = resolution.getScaledWidth();
        int height = resolution.getScaledHeight();
        long requested = requestedTerminal;
        if (requested == terminalId) {
            send(terminalId, requestedSequence, width, height);
            requestedTerminal = 0L;
            requestedSequence = 0;
            lastTerminal = terminalId;
            lastWidth = width;
            lastHeight = height;
            cooldown = 10;
            return;
        }
        if (terminalId != lastTerminal || width != lastWidth || height != lastHeight) {
            if (cooldown == 0) {
                send(terminalId, 0, width, height);
                lastTerminal = terminalId;
                lastWidth = width;
                lastHeight = height;
                cooldown = 10;
            }
        }
    }

    private static void send(long terminalId, int sequence, int width, int height) {
        GlassesNetwork.sendResolutionReply(terminalId, sequence, width, height);
    }

    static void resetForTest() {
        requestedTerminal = 0L;
        requestedSequence = 0;
        lastTerminal = 0L;
        lastWidth = 0;
        lastHeight = 0;
        cooldown = 0;
    }
}
