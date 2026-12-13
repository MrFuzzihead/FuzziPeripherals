package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.GuiIngameForge;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Minimal W2 capture screen. */
@SideOnly(Side.CLIENT)
public final class GuiGlassesCapture extends GuiScreen {

    private final long terminalId;
    private int lastMouseX = -1;
    private int lastMouseY = -1;
    private int pendingDragX;
    private int pendingDragY;
    private boolean dragPending;
    private int dragCooldown;
    private boolean previousRenderHealth;

    public GuiGlassesCapture(long terminalId) {
        this.terminalId = terminalId;
    }

    @Override
    public void initGui() {
        ClientGlassesCaptureState.stopped = false;
        previousRenderHealth = GuiIngameForge.renderHealth;
        Keyboard.enableRepeatEvents(ClientGlassesCaptureState.keyRepeat);
        applyHudVisibility();
        GlassesNetwork.sendCapture(terminalId, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        GuiIngameForge.renderHealth = previousRenderHealth;
        GlassesNetwork.sendCapture(terminalId, GlassesCaptureMessage.CAPTURE_STOP, 0, 0, 0, 0, 0, 0);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        GlassesNetwork.sendCapture(terminalId, GlassesCaptureMessage.KEY_DOWN, keyCode, typedChar, 0, 0, 0, 0);
    }

    @Override
    public void handleKeyboardInput() {
        int key = Keyboard.getEventKey();
        if (key != Keyboard.KEY_ESCAPE && !Keyboard.getEventKeyState()) {
            GlassesNetwork.sendCapture(terminalId, GlassesCaptureMessage.KEY_UP, key, 0, 0, 0, 0, 0);
        }
        super.handleKeyboardInput();
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int x = Mouse.getEventX() * width / mc.displayWidth;
        int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        int button = Mouse.getEventButton();
        int wheel = Mouse.getEventDWheel();
        if (button >= 0) {
            GlassesNetwork.sendCapture(
                terminalId,
                Mouse.getEventButtonState() ? GlassesCaptureMessage.MOUSE_DOWN : GlassesCaptureMessage.MOUSE_UP,
                button,
                0,
                x,
                y,
                0,
                0);
        }
        if (wheel != 0) {
            GlassesNetwork.sendCapture(terminalId, GlassesCaptureMessage.MOUSE_SCROLL, 0, 0, x, y, wheel, 0);
        }
        if (lastMouseX >= 0) {
            int dx = x - lastMouseX;
            int dy = y - lastMouseY;
            int threshold = Math.max(0, ClientGlassesCaptureState.dragThreshold);
            if (dx * dx + dy * dy >= threshold * threshold) {
                pendingDragX = x;
                pendingDragY = y;
                dragPending = true;
            }
        }
        lastMouseX = x;
        lastMouseY = y;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        Keyboard.enableRepeatEvents(ClientGlassesCaptureState.keyRepeat);
        if (ClientGlassesCaptureState.stopped) {
            mc.displayGuiScreen(null);
            return;
        }
        applyHudVisibility();
        if (dragCooldown > 0) {
            dragCooldown--;
        }
        if (dragPending && dragCooldown == 0) {
            GlassesNetwork
                .sendCapture(terminalId, GlassesCaptureMessage.MOUSE_DRAG, 0, 0, pendingDragX, pendingDragY, 0, 0);
            dragPending = false;
            dragCooldown = Math.max(0, ClientGlassesCaptureState.dragPeriod);
        }
    }

    private void applyHudVisibility() {
        GuiIngameForge.renderHealth = previousRenderHealth && ClientGlassesCaptureState.hudVisible;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, ClientGlassesCaptureState.background);
        GlassesOverlayRenderer.renderForCurrentPlayer();
        drawCenteredString(fontRendererObj, "Glasses capture - Esc to close", width / 2, 10, 0xFFFFFF);
    }
}
