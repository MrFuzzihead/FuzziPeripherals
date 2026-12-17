package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

/** W3b dispatch authorization, disabled widgets, exact event payloads, cleanup and rate-window gaps. */
class GlassesWidgetEventsGapTest {

    private boolean oldEnabled;
    private int oldPerSecond;
    private int oldInputsPerTick;
    private int oldTextLength;
    private int oldInputBytes;
    private int oldMaxComposed;
    private int oldMaxWidgets;
    private int oldMaxObjects;

    @BeforeEach
    void captureConfig() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldPerSecond = Config.glassesMaxWidgetInputsPerSecond;
        oldInputsPerTick = Config.glassesInputEventsPerTick;
        oldTextLength = Config.glassesMaxWidgetTextLength;
        oldInputBytes = Config.glassesMaxWidgetInputBytes;
        oldMaxComposed = Config.glassesMaxComposedCoordinate;
        oldMaxWidgets = Config.glassesMaxWidgets;
        oldMaxObjects = Config.glassesMaxObjects;
        Config.glassesWidgetsEnabled = true;
        Config.glassesMaxWidgetInputsPerSecond = 32;
        Config.glassesInputEventsPerTick = 64;
        GlassesCaptureEvents.resetForTest();
    }

    @AfterEach
    void cleanup() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxWidgetInputsPerSecond = oldPerSecond;
        Config.glassesInputEventsPerTick = oldInputsPerTick;
        Config.glassesMaxWidgetTextLength = oldTextLength;
        Config.glassesMaxWidgetInputBytes = oldInputBytes;
        Config.glassesMaxComposedCoordinate = oldMaxComposed;
        Config.glassesMaxWidgets = oldMaxWidgets;
        Config.glassesMaxObjects = oldMaxObjects;
        GlassesCaptureEvents.resetForTest();
        GlassesHostRegistry.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void disabledWidgetsInvalidActionsAndWrongFocusTargetsAreIgnored() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject enabled = host.getGlobalSurface()
            .addButton(0, 0, 20, 10, "enabled", null);
        ButtonObject disabled = host.getGlobalSurface()
            .addButtonWithId(20, 30, 0, 20, 10, "disabled", null);
        disabled.setDisabled(true);
        TextFieldObject field = host.getGlobalSurface()
            .addTextField(60, 0, 20, 10, "field", 8, null);
        TextObject plain = host.getGlobalSurface()
            .addText(90, 0, "plain", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);

        enqueueClick(player, 99L, 35, 5);
        drain();
        assertTrue(host.events.isEmpty());
        assertNull(host.getActiveWidget(player));

        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, 20);
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, 0);
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, plain.getId());
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, 999);
        drain();
        assertTrue(host.events.isEmpty());
        assertNull(host.getWidgetFocus(player));

        host.hidePrivate = true;
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.PRIVATE, field.getId());
        drain();
        assertTrue(host.events.isEmpty(), "private focus is dropped when the host has no private surface");
        host.hidePrivate = false;

        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, field.getId());
        drain();
        assertEquals(Collections.singletonList("glasses_widget_focus"), host.events);
        assertEquals(
            field.getId(),
            host.getWidgetFocus(player)
                .getWidgetId());

        field.setDisabled(true);
        host.clearEvents();
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "blocked");
        enqueueAction(player, 99L, GlassesWidgetInputMessage.SUBMIT, GlassesSurfaceType.GLOBAL, field.getId());
        drain();
        assertTrue(host.events.isEmpty());
        assertEquals("field", field.getText());

        field.setDisabled(false);
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), null);
        drain();
        assertEquals("", field.getText());
        assertEquals(Collections.singletonList("glasses_widget_text"), host.events);
        assertEquals("", host.lastArgs()[5]);

        host.clearEvents();
        Config.glassesMaxWidgetTextLength = 2;
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "abc");
        drain();
        assertTrue(host.events.isEmpty(), "oversized text is dropped before reaching the field");
        assertEquals("", field.getText());
        Config.glassesMaxWidgetTextLength = oldTextLength;

        host.clearEvents();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, enabled.getId());
        enqueueAction(player, 99L, GlassesWidgetInputMessage.SUBMIT, GlassesSurfaceType.GLOBAL, field.getId());
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "wrong");
        drain();
        assertEquals(Arrays.asList("glasses_widget_blur", "glasses_widget_focus"), host.events);
        assertEquals("", field.getText());

        host.clearEvents();
        enqueueRaw(player, new GlassesWidgetInputMessage(99L, 99, GlassesSurfaceType.GLOBAL, 1, 0, 0, 0, ""));
        enqueueAction(player, 99L, GlassesWidgetInputMessage.RELEASE, GlassesSurfaceType.GLOBAL, 0);
        enqueueAction(player, 99L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, 0);
        drain();
        assertEquals(Collections.singletonList("glasses_widget_blur"), host.events);

        host.clearEvents();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, 0);
        drain();
        assertTrue(host.events.isEmpty(), "blur without focus is a no-op");

        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, field.getId());
        drain();
        host.clearEvents();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, enabled.getId());
        drain();
        assertTrue(host.events.isEmpty());
        assertEquals(
            field.getId(),
            host.getWidgetFocus(player)
                .getWidgetId());
        enqueueAction(player, 99L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, 0);
        drain();
        assertEquals(Collections.singletonList("glasses_widget_blur"), host.events);
        assertNull(host.getWidgetFocus(player));

        host.clearEvents();
        Config.glassesWidgetsEnabled = false;
        GlassesWidgetEvents.enqueue(player, click(99L, 5, 5));
        GlassesWidgetEvents.dispatch(player, click(99L, 5, 5));
        GlassesWidgetEvents.enqueue(null, click(99L, 5, 5));
        GlassesWidgetEvents.enqueue(player, null);
        GlassesWidgetEvents.dispatch(null, click(99L, 5, 5));
        GlassesWidgetEvents.dispatch(player, null);
        drain();
        assertTrue(host.events.isEmpty());
        Config.glassesWidgetsEnabled = true;
    }

    @Test
    void eventPayloadsAreExactAcrossClickFocusBlurTextAndSubmit() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButtonWithId(1, 0, 0, 20, 10, "OK", null);
        TextFieldObject field = host.getGlobalSurface()
            .addTextFieldWithId(2, 30, 0, 20, 10, "seed", 8, null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        String uuid = player.getUniqueID()
            .toString();
        String name = player.getCommandSenderName();
        String terminal = TerminalId.format(99L);
        startCapture(host, player, 99L);

        enqueueClick(player, 99L, 5, 5, 2);
        drain();
        assertEquals(Collections.singletonList("glasses_widget_click"), host.events);
        assertArrayEqualsPayload(host.lastArgs(), terminal, name, uuid, button.getId(), "global", "button", 5, 5, 2);

        host.clearEvents();
        enqueueClick(player, 99L, 35, 5, 1);
        drain();
        assertEquals(Arrays.asList("glasses_widget_click", "glasses_widget_focus"), host.events);
        assertArrayEqualsPayload(
            host.argsList.get(0),
            terminal,
            name,
            uuid,
            field.getId(),
            "global",
            "text_field",
            35,
            5,
            1);
        assertArrayEqualsPayload(host.argsList.get(1), terminal, name, uuid, field.getId(), "global", "text_field");

        host.clearEvents();
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "abc");
        drain();
        assertEquals(Collections.singletonList("glasses_widget_text"), host.events);
        assertArrayEqualsPayload(host.lastArgs(), terminal, name, uuid, field.getId(), "global", "abc");

        host.clearEvents();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.SUBMIT, GlassesSurfaceType.GLOBAL, field.getId());
        drain();
        assertEquals(Collections.singletonList("glasses_widget_submit"), host.events);
        assertArrayEqualsPayload(host.lastArgs(), terminal, name, uuid, field.getId(), "global", "abc");

        host.clearEvents();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, field.getId());
        drain();
        assertEquals(Collections.singletonList("glasses_widget_blur"), host.events);
        assertArrayEqualsPayload(host.lastArgs(), terminal, name, uuid, field.getId(), "global", "text_field");
        assertNull(host.getActiveWidget(player));

        host.clearEvents();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, button.getId());
        drain();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, button.getId());
        drain();
        assertEquals(Collections.singletonList("glasses_widget_focus"), host.events, "same-widget focus is a no-op");
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, field.getId());
        drain();
        assertEquals(Arrays.asList("glasses_widget_focus", "glasses_widget_blur", "glasses_widget_focus"), host.events);
    }

    @Test
    void rateWindowUsesMinimumOneResetsAfterASecondAndClearsWithPlayerState() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButton(0, 0, 20, 20, "OK", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);

        Config.glassesMaxWidgetInputsPerSecond = 0;
        enqueueClick(player, 99L, 5, 5);
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertEquals(1, host.events.size(), "a zero configured limit still allows one action per window");

        GlassesCaptureEvents.resetForTest();
        host.clearEvents();
        Config.glassesMaxWidgetInputsPerSecond = 1;
        startCapture(host, player, 99L);
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertEquals(1, host.events.size());
        GlassesWidgetEvents.clearPlayerState(player);
        startCapture(host, player, 99L);
        host.clearEvents();
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertEquals(1, host.events.size(), "clearing player state resets the rate window");

        GlassesCaptureEvents.resetForTest();
        startCapture(host, player, 99L);
        host.clearEvents();
        enqueueClick(player, 99L, 5, 5);
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertEquals(1, host.events.size());
        Thread.sleep(1100L);
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertEquals(2, host.events.size(), "the per-second window resets after one second");
    }

    @Test
    void widgetQueueBoundsNullsAndTerminalCaptureCleanup() throws Exception {
        Config.glassesWidgetsEnabled = true;
        Config.glassesInputEventsPerTick = 64;
        GlassesCaptureEvents.resetForTest();
        GlassesWidgetInputMessage msg = click(1L, 0, 0);
        assertFalse(GlassesCaptureEvents.enqueueWidget(null, msg));
        assertFalse(GlassesCaptureEvents.enqueueWidget(mock(EntityPlayerMP.class), null));
        GlassesWidgetInputMessage valid = click(99L, 5, 5);
        for (int i = 0; i < 256; i++) {
            assertTrue(GlassesCaptureEvents.enqueueWidget(mock(EntityPlayerMP.class), valid), "entry " + i);
        }
        assertFalse(GlassesCaptureEvents.enqueueWidget(mock(EntityPlayerMP.class), valid));
        GlassesCaptureEvents.enqueue(
            mock(EntityPlayerMP.class),
            new GlassesCaptureMessage(99L, GlassesCaptureMessage.KEY_DOWN, 1, 1, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();

        GlassesCaptureEvents.resetForTest();
        WidgetHost host = new WidgetHost(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButton(0, 0, 20, 20, "OK", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);
        GlassesWidgetEvents.clearTerminal(0L, host);
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertEquals(1, host.events.size(), "terminal 0 cleanup leaves capture active");

        host.clearEvents();
        GlassesWidgetEvents.clearTerminal(99L, host);
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertTrue(host.events.isEmpty(), "terminal cleanup removes active capture");

        GlassesCaptureEvents.resetForTest();
        startCapture(host, player, 99L);
        host.clearEvents();
        GlassesWidgetEvents.setCaptureActive(host, player, 99L, false);
        assertFalse(host.isWidgetCaptureActive(player));
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertTrue(host.events.isEmpty(), "explicit capture deactivation drops widget input");

        GlassesCaptureEvents.resetForTest();
        startCapture(host, player, 99L);
        host.clearEvents();
        host.throwOnQueue = true;
        enqueueClick(player, 99L, 5, 5);
        drain();
        assertEquals(
            button.getId(),
            host.getActiveWidget(player)
                .getWidgetId(),
            "a throwing queue still activates");

        GlassesWidgetEvents.setCaptureActive(null, null, 1L, true);
        GlassesWidgetEvents.setCaptureActive(null, null, 1L, false);
        GlassesWidgetEvents.clearPlayerState((EntityPlayerMP) null);
        GlassesWidgetEvents.clearPlayerState(null, null, 0L);
    }

    private static void assertArrayEqualsPayload(Object[] actual, Object... expected) {
        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], "payload index " + i);
        }
    }

    private static void startCapture(WidgetHost host, EntityPlayerMP player, long terminalId) {
        GlassesCaptureEvents.enqueue(
            player,
            new GlassesCaptureMessage(terminalId, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        drain();
        host.clearEvents();
    }

    private static void drain() {
        GlassesCaptureEvents.drainForTest();
    }

    private static void enqueueRaw(EntityPlayerMP player, GlassesWidgetInputMessage message) {
        GlassesWidgetEvents.enqueue(player, message);
    }

    private static GlassesWidgetInputMessage click(long terminalId, int x, int y) {
        return click(terminalId, x, y, 1);
    }

    private static GlassesWidgetInputMessage click(long terminalId, int x, int y, int button) {
        return new GlassesWidgetInputMessage(
            terminalId,
            GlassesWidgetInputMessage.CLICK,
            GlassesSurfaceType.GLOBAL,
            0,
            x,
            y,
            button,
            "");
    }

    private static void enqueueClick(EntityPlayerMP player, long terminalId, int x, int y) {
        enqueueClick(player, terminalId, x, y, 1);
    }

    private static void enqueueClick(EntityPlayerMP player, long terminalId, int x, int y, int button) {
        GlassesWidgetEvents.enqueue(player, click(terminalId, x, y, button));
    }

    private static void enqueueText(EntityPlayerMP player, long terminalId, GlassesSurfaceType surface, int widgetId,
        String text) {
        GlassesWidgetEvents.enqueue(
            player,
            new GlassesWidgetInputMessage(
                terminalId,
                GlassesWidgetInputMessage.TEXT,
                surface,
                widgetId,
                0,
                0,
                0,
                text));
    }

    private static void enqueueAction(EntityPlayerMP player, long terminalId, int action, GlassesSurfaceType surface,
        int widgetId) {
        GlassesWidgetEvents
            .enqueue(player, new GlassesWidgetInputMessage(terminalId, action, surface, widgetId, 0, 0, 0, ""));
    }

    private static EntityPlayerMP playerWithTerminal(long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        player.worldObj = mock(World.class);
        when(player.getCommandSenderName()).thenReturn("TestPlayer");
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, terminalId);
        inventory.armorInventory[3] = glasses;
        return player;
    }

    private static final class WidgetHost implements DisplayHost {

        private final GlassesHostState state;
        private final List<String> events = new ArrayList<>();
        private final List<Object[]> argsList = new ArrayList<>();
        private boolean hidePrivate;
        private boolean throwOnQueue;

        private WidgetHost(long terminalId) {
            this.state = new GlassesHostState(terminalId);
        }

        private void clearEvents() {
            events.clear();
            argsList.clear();
        }

        private Object[] lastArgs() {
            return argsList.get(argsList.size() - 1);
        }

        @Override
        public long getTerminalId() {
            return state.getTerminalId();
        }

        @Override
        public GlassesSurface getSurface() {
            return getGlobalSurface();
        }

        @Override
        public GlassesSurface getGlobalSurface() {
            return state.getGlobalSurface();
        }

        @Override
        public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
            return state.getPrivateSurface(player);
        }

        @Override
        public List<GlassesSurface> getSurfaces(EntityPlayerMP player) {
            return hidePrivate ? Collections.singletonList(getGlobalSurface()) : state.getSurfaces(player);
        }

        @Override
        public GlassesWidgetFocus getWidgetFocus(EntityPlayerMP player) {
            return state.getWidgetFocus(player);
        }

        @Override
        public void setWidgetFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {
            state.setWidgetFocus(player, focus);
        }

        @Override
        public void clearWidgetFocus(EntityPlayerMP player) {
            state.clearWidgetFocus(player);
        }

        @Override
        public GlassesWidgetFocus getActiveWidget(EntityPlayerMP player) {
            return state.getActiveWidget(player);
        }

        @Override
        public void setActiveWidget(EntityPlayerMP player, GlassesWidgetFocus active) {
            state.setActiveWidget(player, active);
        }

        @Override
        public void clearActiveWidget(EntityPlayerMP player) {
            state.clearActiveWidget(player);
        }

        @Override
        public boolean isWidgetCaptureActive(EntityPlayerMP player) {
            return state.isWidgetCaptureActive(player);
        }

        @Override
        public void setWidgetCaptureActive(EntityPlayerMP player, boolean active) {
            state.setWidgetCaptureActive(player, active);
        }

        @Override
        public void clearPlayerWidgetState(EntityPlayerMP player) {
            state.clearPlayerWidgetState(player);
        }

        @Override
        public void queueInput(String event, Object[] args) {
            if (throwOnQueue) {
                throw new IllegalStateException("host teardown");
            }
            events.add(event);
            argsList.add(args);
        }

        @Override
        public List<EntityPlayerMP> getUsers() {
            return Collections.emptyList();
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
