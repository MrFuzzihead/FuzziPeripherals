package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.GuiIngameForge;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Minimal W2 capture screen with W3b widget input routing. */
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
    private GlassesWidgetFocus pressedWidget;
    private GlassesWidgetFocus editFocus;
    private String editText = "";
    private String editSent = "";
    private String editAuthoritative = "";

    public GuiGlassesCapture(long terminalId) {
        this.terminalId = terminalId;
    }

    @Override
    public void initGui() {
        ClientGlassesCaptureState.stopped = false;
        ClientGlassesWidgetState.clear(terminalId);
        pressedWidget = null;
        editFocus = null;
        editText = "";
        editSent = "";
        editAuthoritative = "";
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
        pressedWidget = null;
        editFocus = null;
        ClientGlassesWidgetState.clear(terminalId);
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
        routeWidgetKey(typedChar, keyCode);
    }

    private void routeWidgetKey(char typedChar, int keyCode) {
        if (!Config.glassesWidgetsEnabled) {
            return;
        }
        GlassesWidgetFocus focus = ClientGlassesWidgetState.getFocus(terminalId);
        if (focus == null || focus.getTerminalId() != terminalId) {
            return;
        }
        GlassesTypedSnapshot snapshot = ClientGlassesState.getTyped(terminalId, focus.getSurfaceType());
        GlassesObjectEntry entry = ClientGlassesWidgetRouter.findById(snapshot, focus.getWidgetId());
        if (entry == null || entry.type != GlassesObjectEntry.TEXT_FIELD || entry.disabled) {
            return;
        }
        String authoritative = GlassesWidgetAppearance.displayText(terminalId, focus.getSurfaceType(), entry);
        if (editFocus == null || !editFocus.equals(focus)) {
            editFocus = focus;
            editText = authoritative;
            editSent = authoritative;
            editAuthoritative = authoritative;
        } else if (!editAuthoritative.equals(authoritative)) {
            editText = authoritative;
            editSent = authoritative;
            editAuthoritative = authoritative;
        }
        ClientGlassesWidgetRouter.KeyEdit edit = ClientGlassesWidgetRouter
            .applyKey(entry, editText, typedChar, keyCode);
        if (edit.isSubmit()) {
            if (!editText.equals(editSent)) {
                sendWidgetText(focus, editText);
                editSent = editText;
            }
            GlassesNetwork.sendWidgetInput(
                terminalId,
                GlassesWidgetInputMessage.SUBMIT,
                focus.getSurfaceType(),
                focus.getWidgetId(),
                0,
                0,
                0,
                "");
            return;
        }
        if (edit.isChanged()) {
            editText = edit.getText();
            sendWidgetText(focus, editText);
            editSent = editText;
        }
    }

    private void sendWidgetText(GlassesWidgetFocus focus, String text) {
        GlassesNetwork.sendWidgetInput(
            terminalId,
            GlassesWidgetInputMessage.TEXT,
            focus.getSurfaceType(),
            focus.getWidgetId(),
            0,
            0,
            0,
            text);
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
            if (Mouse.getEventButtonState()) {
                routeWidgetMouseDown(button, x, y);
            } else {
                routeWidgetMouseUp(button, x, y);
            }
        }
        if (mc.currentScreen != this) {
            return;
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

    private void routeWidgetMouseDown(int button, int x, int y) {
        if (button != 0) {
            return;
        }
        GlassesTypedSnapshot global = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.GLOBAL);
        GlassesTypedSnapshot privateSurface = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.PRIVATE);
        ClientGlassesWidgetRouter.Hit hit = Config.glassesWidgetsEnabled
            ? ClientGlassesWidgetRouter.findWidget(terminalId, global, privateSurface, width, height, x, y)
            : null;
        GlassesCaptureLayout.PointerAction action = GlassesCaptureLayout
            .pointerAction(Config.glassesWidgetsEnabled, hit != null, x, y, width, height);
        switch (action) {
            case WIDGET:
                pressedWidget = new GlassesWidgetFocus(terminalId, hit.getSurfaceType(), hit.getWidgetId());
                GlassesNetwork.sendWidgetInput(
                    terminalId,
                    GlassesWidgetInputMessage.CLICK,
                    hit.getSurfaceType(),
                    hit.getWidgetId(),
                    x,
                    y,
                    button,
                    "");
                if (hit.isTextField()) {
                    GlassesNetwork.sendWidgetInput(
                        terminalId,
                        GlassesWidgetInputMessage.FOCUS,
                        hit.getSurfaceType(),
                        hit.getWidgetId(),
                        x,
                        y,
                        button,
                        "");
                }
                return;
            case CLOSE:
                pressedWidget = null;
                mc.displayGuiScreen(null);
                return;
            case BLUR:
                GlassesWidgetFocus focus = ClientGlassesWidgetState.getFocus(terminalId);
                if (focus != null) {
                    GlassesNetwork.sendWidgetInput(
                        terminalId,
                        GlassesWidgetInputMessage.BLUR,
                        focus.getSurfaceType(),
                        focus.getWidgetId(),
                        x,
                        y,
                        button,
                        "");
                }
                pressedWidget = null;
                return;
            case NONE:
            default:
                pressedWidget = null;
                return;
        }
    }

    private void routeWidgetMouseUp(int button, int x, int y) {
        if (button != 0) {
            return;
        }
        if (pressedWidget != null) {
            if (Config.glassesWidgetsEnabled) {
                GlassesNetwork.sendWidgetInput(
                    terminalId,
                    GlassesWidgetInputMessage.RELEASE,
                    pressedWidget.getSurfaceType(),
                    pressedWidget.getWidgetId(),
                    x,
                    y,
                    button,
                    "");
            }
            pressedWidget = null;
        }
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
        GlassesTypedSnapshot global = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.GLOBAL);
        GlassesTypedSnapshot privateSurface = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.PRIVATE);
        ClientGlassesWidgetRouter.Hit hoverHit = Config.glassesWidgetsEnabled
            ? ClientGlassesWidgetRouter.findWidget(terminalId, global, privateSurface, width, height, mouseX, mouseY)
            : null;
        GlassesWidgetFocus hovered = hoverHit == null ? null
            : new GlassesWidgetFocus(terminalId, hoverHit.getSurfaceType(), hoverHit.getWidgetId());
        GlassesOverlayRenderer.renderForCurrentPlayer(hovered, pressedWidget);
        boolean closeHovered = hoverHit == null && GlassesCaptureLayout.closeButton(width, height)
            .contains(mouseX, mouseY);
        GlassesCaptureChromeRenderer
            .render(mc, fontRendererObj, width, height, isEditingWidget(), Config.glassesWidgetsEnabled, closeHovered);
    }

    private boolean isEditingWidget() {
        if (!Config.glassesWidgetsEnabled) {
            return false;
        }
        GlassesWidgetFocus focus = ClientGlassesWidgetState.getFocus(terminalId);
        if (focus == null || focus.getTerminalId() != terminalId) {
            return false;
        }
        GlassesTypedSnapshot snapshot = ClientGlassesState.getTyped(terminalId, focus.getSurfaceType());
        GlassesObjectEntry entry = ClientGlassesWidgetRouter.findById(snapshot, focus.getWidgetId());
        return entry != null && entry.type == GlassesObjectEntry.TEXT_FIELD && !entry.disabled;
    }
}
