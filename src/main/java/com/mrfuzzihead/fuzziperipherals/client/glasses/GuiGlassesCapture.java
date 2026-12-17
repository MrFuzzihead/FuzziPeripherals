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
    private static final int KEYBOARD_PRESS_MIN_TICKS = 5;

    private GlassesWidgetFocus pressedWidget;
    private final GlassesKeyboardPressFeedback keyboardPress = new GlassesKeyboardPressFeedback();
    private GlassesWidgetFocus editorFocus;
    private GlassesTextEdit editor;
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
        keyboardPress.clear();
        clearEditor();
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
        keyboardPress.clear();
        clearEditor();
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
        routeWidgetKey(typedChar, keyCode, isShiftDown(), isControlDown());
    }

    private void routeWidgetKey(char typedChar, int keyCode, boolean shift, boolean ctrl) {
        if (!Config.glassesWidgetsEnabled) {
            return;
        }
        if (keyCode == ClientGlassesWidgetRouter.KEY_TAB) {
            handleFocusTraversal(shift);
            return;
        }
        GlassesWidgetFocus focus = ClientGlassesWidgetState.getFocus(terminalId);
        if (focus == null || focus.getTerminalId() != terminalId) {
            return;
        }
        GlassesTypedSnapshot snapshot = ClientGlassesState.getTyped(terminalId, focus.getSurfaceType());
        GlassesObjectEntry entry = ClientGlassesWidgetRouter.findById(snapshot, focus.getWidgetId());
        if (entry == null || entry.disabled) {
            return;
        }
        if (entry.type == GlassesObjectEntry.BUTTON) {
            if (keyCode == ClientGlassesWidgetRouter.KEY_ENTER || keyCode == ClientGlassesWidgetRouter.KEY_NUMPAD_ENTER
                || keyCode == ClientGlassesWidgetRouter.KEY_SPACE) {
                keyboardPress.press(focus, keyCode, KEYBOARD_PRESS_MIN_TICKS);
                GlassesNetwork.sendWidgetInput(
                    terminalId,
                    GlassesWidgetInputMessage.ACTIVATE,
                    focus.getSurfaceType(),
                    focus.getWidgetId(),
                    0,
                    0,
                    -1,
                    "");
            }
            return;
        }
        if (entry.type != GlassesObjectEntry.TEXT_FIELD) {
            return;
        }
        syncEditorFromState();
        if (editor == null || editorFocus == null || !editorFocus.equals(focus)) {
            String authoritative = GlassesWidgetAppearance.displayText(terminalId, focus.getSurfaceType(), entry);
            editor = GlassesTextEdit.atEnd(authoritative);
            editorFocus = focus;
            editAuthoritative = authoritative;
            editSent = authoritative;
        }
        String clipboard = ctrl && keyCode == ClientGlassesWidgetRouter.KEY_V ? readClipboard() : null;
        GlassesTextEdit.Result result = editor.pressKey(entry, keyCode, typedChar, shift, ctrl, clipboard);
        editor = result.getState();
        if (result.getClipboardToSet() != null) {
            writeClipboard(result.getClipboardToSet());
        }
        if (result.isSubmit()) {
            if (!editor.getText()
                .equals(editSent)) {
                sendWidgetText(focus, editor.getText());
                editSent = editor.getText();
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
        if (result.isChanged()) {
            sendWidgetText(focus, editor.getText());
            editSent = editor.getText();
        }
    }

    private boolean handleFocusTraversal(boolean reverse) {
        GlassesTypedSnapshot global = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.GLOBAL);
        GlassesTypedSnapshot privateSurface = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.PRIVATE);
        GlassesWidgetFocus current = ClientGlassesWidgetState.getFocus(terminalId);
        if (editor != null && editorFocus != null
            && current != null
            && editorFocus.equals(current)
            && !editor.getText()
                .equals(editSent)) {
            sendWidgetText(current, editor.getText());
            editSent = editor.getText();
        }
        GlassesWidgetFocus next = ClientGlassesWidgetRouter
            .nextFocus(terminalId, global, privateSurface, current, reverse);
        if (next == null) {
            return false;
        }
        if (current != null && next.matches(terminalId, current.getSurfaceType(), current.getWidgetId())) {
            return true;
        }
        GlassesNetwork.sendWidgetInput(
            terminalId,
            GlassesWidgetInputMessage.FOCUS,
            next.getSurfaceType(),
            next.getWidgetId(),
            0,
            0,
            -1,
            "");
        keyboardPress.clear();
        clearEditor();
        return true;
    }

    private void syncEditorFromState() {
        if (!Config.glassesWidgetsEnabled) {
            clearEditor();
            return;
        }
        GlassesWidgetFocus focus = ClientGlassesWidgetState.getFocus(terminalId);
        if (focus == null || focus.getTerminalId() != terminalId) {
            return;
        }
        GlassesTypedSnapshot snapshot = ClientGlassesState.getTyped(terminalId, focus.getSurfaceType());
        GlassesObjectEntry entry = ClientGlassesWidgetRouter.findById(snapshot, focus.getWidgetId());
        if (entry == null || entry.type != GlassesObjectEntry.TEXT_FIELD || entry.disabled) {
            clearEditor();
            return;
        }
        String authoritative = GlassesWidgetAppearance.displayText(terminalId, focus.getSurfaceType(), entry);
        if (editorFocus != null && !editorFocus.equals(focus)) {
            // A local click/Tab focus request may still be waiting for the server focus echo. Keep the local editor
            // state while the echoed focus is another text field; if the server focus moved to a non-field, clear it.
            if (entry == null || entry.type != GlassesObjectEntry.TEXT_FIELD || entry.disabled) {
                clearEditor();
            }
            return;
        }
        if (editorFocus == null || editor == null) {
            editor = GlassesTextEdit.atEnd(authoritative);
            editorFocus = focus;
            editAuthoritative = authoritative;
            editSent = authoritative;
            return;
        }
        if (!authoritative.equals(editAuthoritative)) {
            editAuthoritative = authoritative;
            if (!authoritative.equals(editor.getText())) {
                editor = GlassesTextEdit.atEnd(authoritative);
            }
            editSent = authoritative;
        }
    }

    private void clearEditor() {
        editorFocus = null;
        editor = null;
        editSent = "";
        editAuthoritative = "";
    }

    private static boolean isShiftDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    private static boolean isControlDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
    }

    private static String readClipboard() {
        try {
            String value = GuiScreen.getClipboardString();
            return value == null ? "" : value;
        } catch (RuntimeException | LinkageError ignored) {
            return "";
        }
    }

    private static void writeClipboard(String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        try {
            GuiScreen.setClipboardString(value);
        } catch (RuntimeException | LinkageError ignored) {
            // Clipboard failures must not interrupt capture input.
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
        boolean keyDown = Keyboard.getEventKeyState();
        if (key != Keyboard.KEY_ESCAPE && !keyDown) {
            GlassesNetwork.sendCapture(terminalId, GlassesCaptureMessage.KEY_UP, key, 0, 0, 0, 0, 0);
        }
        super.handleKeyboardInput();
    }

    private static boolean isActivationKey(int keyCode) {
        return keyCode == ClientGlassesWidgetRouter.KEY_ENTER || keyCode == ClientGlassesWidgetRouter.KEY_NUMPAD_ENTER
            || keyCode == ClientGlassesWidgetRouter.KEY_SPACE;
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
                    placeCaretFromClick(hit, isShiftDown());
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
                clearEditor();
                return;
            case NONE:
            default:
                pressedWidget = null;
                return;
        }
    }

    private void placeCaretFromClick(ClientGlassesWidgetRouter.Hit hit, boolean extendSelection) {
        GlassesObjectEntry entry = hit.getEntry();
        if (entry == null) {
            return;
        }
        GlassesWidgetFocus target = new GlassesWidgetFocus(terminalId, hit.getSurfaceType(), hit.getWidgetId());
        String text = GlassesWidgetAppearance.displayText(terminalId, hit.getSurfaceType(), entry);
        float padding = GlassesUiGeometry.horizontalPadding(entry.width);
        float maxTextWidth = GlassesUiGeometry.textMaxWidth(entry.width, padding);
        float localTextX = hit.getLocalX() - GlassesUiGeometry.textLeft(0.0F, entry.width, padding);
        int caret = ClientGlassesWidgetRouter.caretIndexAtX(
            text,
            localTextX,
            maxTextWidth,
            fontRendererObj == null ? value -> value.length() * 6 : fontRendererObj::getStringWidth);
        if (editor != null && editorFocus != null
            && editorFocus.equals(target)
            && extendSelection
            && text.equals(editor.getText())) {
            editor = editor.withCaret(caret, true);
        } else {
            editor = new GlassesTextEdit(text, caret, caret);
        }
        editorFocus = target;
        editAuthoritative = text;
        editSent = text;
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
        int pressKey = keyboardPress.getKeyCode();
        keyboardPress.tick(pressKey >= 0 && Keyboard.isKeyDown(pressKey));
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
        syncEditorFromState();
        GlassesTypedSnapshot global = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.GLOBAL);
        GlassesTypedSnapshot privateSurface = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.PRIVATE);
        ClientGlassesWidgetRouter.Hit hoverHit = Config.glassesWidgetsEnabled
            ? ClientGlassesWidgetRouter.findWidget(terminalId, global, privateSurface, width, height, mouseX, mouseY)
            : null;
        GlassesWidgetFocus hovered = hoverHit == null ? null
            : new GlassesWidgetFocus(terminalId, hoverHit.getSurfaceType(), hoverHit.getWidgetId());
        GlassesWidgetFocus keyboardPressed = keyboardPress.current();
        GlassesWidgetFocus visualPressed = keyboardPressed != null ? keyboardPressed : pressedWidget;
        GlassesOverlayRenderer.renderForCurrentPlayer(hovered, visualPressed, editorFocus, editor);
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
