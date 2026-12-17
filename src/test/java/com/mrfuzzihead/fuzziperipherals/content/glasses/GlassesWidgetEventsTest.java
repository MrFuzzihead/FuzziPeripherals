package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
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
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;

/** W3b server dispatch: auth, capture gating, hit-testing, focus/text transitions, limits and cleanup. */
class GlassesWidgetEventsTest {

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
    void widgetInputRequiresAuthHostAcceptanceAndActiveCapture() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButton(0, 0, 100, 100, "OK", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);

        enqueueClick(player, 99L, 50, 50);
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "widget input before CAPTURE_START is dropped");

        startCapture(host, player, 99L);

        host.acceptsUser = false;
        enqueueClick(player, 99L, 50, 50);
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "host-rejected users are dropped");
        host.acceptsUser = true;

        enqueueClick(player, 98L, 50, 50);
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "wrong terminal is dropped");

        EntityPlayerMP other = playerWithTerminal(98L);
        enqueueClick(other, 99L, 50, 50);
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "wearer/terminal mismatch is dropped");

        enqueueClick(player, 99L, 50, 50);
        GlassesCaptureEvents.drainForTest();
        assertEquals(1, host.events.size());
        assertEquals("glasses_widget_click", host.events.get(0));
        assertEquals(button.getId(), host.lastArgs()[3]);
    }

    @Test
    void clickHitTestingPrefersPrivateAndReportsTheDocumentedPayload() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject global = host.getGlobalSurface()
            .addButton(0, 0, 100, 100, "global", null);
        EntityPlayerMP player = playerWithTerminal(99L);
        ButtonObject privateButton = host.getPrivateSurface(player)
            .addButton(0, 0, 100, 100, "private", null);
        GlassesHostRegistry.register(host);
        startCapture(host, player, 99L);

        enqueueClick(player, 99L, 50, 50);
        GlassesCaptureEvents.drainForTest();

        assertEquals(1, host.events.size());
        assertEquals("glasses_widget_click", host.events.get(0));
        Object[] args = host.lastArgs();
        assertEquals(TerminalId.format(99L), args[0]);
        assertEquals(player.getCommandSenderName(), args[1]);
        assertEquals(
            player.getUniqueID()
                .toString(),
            args[2]);
        assertEquals(privateButton.getId(), args[3]);
        assertEquals("private", args[4]);
        assertEquals("button", args[5]);
        assertEquals(50, args[6]);
        assertEquals(50, args[7]);
        assertEquals(1, args[8]);
        assertEquals(
            new GlassesWidgetFocus(99L, GlassesSurfaceType.PRIVATE, privateButton.getId()),
            host.getActiveWidget(player));
        assertNull(host.getWidgetFocus(player));
        assertTrue(global != privateButton);
    }

    @Test
    void relativeWidgetClickUsesCachedResolutionAndSurfaceHitLogic() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        GlassesSurface global = host.getGlobalSurface();
        global.setRelativeMode(100, 50);
        ButtonObject button = global.addButton(10, 10, 20, 10, "relative", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        assertEquals(
            GlassesResolutionCache.Result.ACCEPTED,
            GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(99L, 0, 200, 100)));
        startCapture(host, player, 99L);

        enqueueClick(player, 99L, 40, 30);
        GlassesCaptureEvents.drainForTest();

        assertEquals(1, host.events.size());
        assertEquals(button.getId(), host.lastArgs()[3]);
        assertEquals("global", host.lastArgs()[4]);
    }

    @Test
    void textFieldClickEmitsClickBlurFocusTextAndSubmitInOrder() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        TextFieldObject first = host.getGlobalSurface()
            .addTextField(0, 0, 20, 10, "one", 8, null);
        TextFieldObject second = host.getGlobalSurface()
            .addTextField(50, 0, 20, 10, "two", 8, null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);

        enqueueClick(player, 99L, 5, 5);
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_widget_click", "glasses_widget_focus"), host.events);
        assertEquals(
            new GlassesWidgetFocus(99L, GlassesSurfaceType.GLOBAL, first.getId()),
            host.getWidgetFocus(player));
        Object[] focusArgs = host.argsList.get(1);
        assertEquals(first.getId(), focusArgs[3]);
        assertEquals("global", focusArgs[4]);
        assertEquals("text_field", focusArgs[5]);

        host.events.clear();
        host.argsList.clear();
        enqueueClick(player, 99L, 55, 5);
        GlassesCaptureEvents.drainForTest();
        assertEquals(
            java.util.Arrays.asList("glasses_widget_click", "glasses_widget_blur", "glasses_widget_focus"),
            host.events);
        Object[] blurArgs = host.argsList.get(1);
        assertEquals(first.getId(), blurArgs[3]);
        assertEquals("text_field", blurArgs[5]);
        assertEquals(
            new GlassesWidgetFocus(99L, GlassesSurfaceType.GLOBAL, second.getId()),
            host.getWidgetFocus(player));

        host.events.clear();
        host.argsList.clear();
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, first.getId(), "wrong-target");
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty());
        assertEquals("one", first.getText());

        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, second.getId(), "hello");
        GlassesCaptureEvents.drainForTest();
        assertEquals("hello", second.getText());
        assertEquals(java.util.Arrays.asList("glasses_widget_text"), host.events);
        Object[] textArgs = host.lastArgs();
        assertEquals(second.getId(), textArgs[3]);
        assertEquals("hello", textArgs[5]);

        host.events.clear();
        host.argsList.clear();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.SUBMIT, GlassesSurfaceType.GLOBAL, second.getId());
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_widget_submit"), host.events);
        assertEquals("hello", host.lastArgs()[5]);

        host.events.clear();
        host.argsList.clear();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, second.getId());
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_widget_blur"), host.events);
        assertNull(host.getWidgetFocus(player));
        assertNull(host.getActiveWidget(player));
    }

    @Test
    void textValidationRejectsControlCharactersUnpairedSurrogatesCodepointsAndBytes() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        TextFieldObject field = host.getGlobalSurface()
            .addTextField(0, 0, 20, 10, "", 4, null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, field.getId());
        GlassesCaptureEvents.drainForTest();
        host.events.clear();

        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "ok");
        GlassesCaptureEvents.drainForTest();
        assertEquals("ok", field.getText());
        assertEquals(1, host.events.size());

        host.events.clear();
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "bad\nline");
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "\uD800");
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "12345");
        GlassesCaptureEvents.drainForTest();
        assertEquals("ok", field.getText());
        assertTrue(host.events.isEmpty());

        Config.glassesMaxWidgetInputBytes = 2;
        enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "123");
        GlassesCaptureEvents.drainForTest();
        assertEquals("ok", field.getText());
        assertTrue(host.events.isEmpty());
    }

    @Test
    void focusBlurAndReleaseActionsAreDispatchedAndRequireCapture() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButton(0, 0, 20, 10, "OK", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);

        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, button.getId());
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_widget_focus"), host.events);
        assertEquals(
            new GlassesWidgetFocus(99L, GlassesSurfaceType.GLOBAL, button.getId()),
            host.getWidgetFocus(player));

        host.events.clear();
        enqueueClick(player, 99L, 5, 5);
        GlassesCaptureEvents.drainForTest();
        assertEquals(
            new GlassesWidgetFocus(99L, GlassesSurfaceType.GLOBAL, button.getId()),
            host.getActiveWidget(player));
        enqueueAction(player, 99L, GlassesWidgetInputMessage.RELEASE, GlassesSurfaceType.GLOBAL, button.getId());
        GlassesCaptureEvents.drainForTest();
        assertNull(host.getActiveWidget(player));
        assertEquals(java.util.Arrays.asList("glasses_widget_click"), host.events);

        host.events.clear();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.GLOBAL, button.getId());
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_widget_blur"), host.events);
        assertNull(host.getWidgetFocus(player));
    }

    @Test
    void activateActionClicksFocusedButtonAndRejectsUnfocusedAndNonButtons() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButton(0, 0, 20, 10, "OK", null);
        TextFieldObject field = host.getGlobalSurface()
            .addTextField(30, 0, 20, 10, "text", 8, null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);

        enqueueAction(player, 99L, GlassesWidgetInputMessage.ACTIVATE, GlassesSurfaceType.GLOBAL, button.getId());
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "unfocused keyboard activation is ignored");

        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, button.getId());
        GlassesCaptureEvents.drainForTest();
        host.events.clear();
        host.argsList.clear();

        GlassesWidgetEvents.enqueue(
            player,
            new GlassesWidgetInputMessage(
                99L,
                GlassesWidgetInputMessage.ACTIVATE,
                GlassesSurfaceType.GLOBAL,
                button.getId(),
                0,
                0,
                -1,
                ""));
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_widget_click"), host.events);
        Object[] args = host.lastArgs();
        assertEquals(button.getId(), args[3]);
        assertEquals("global", args[4]);
        assertEquals("button", args[5]);
        assertEquals(0, args[6]);
        assertEquals(0, args[7]);
        assertEquals(-1, args[8]);
        assertEquals(
            new GlassesWidgetFocus(99L, GlassesSurfaceType.GLOBAL, button.getId()),
            host.getWidgetFocus(player),
            "keyboard activation preserves focus");
        assertNull(host.getActiveWidget(player), "keyboard activation does not leave a held active state");

        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, field.getId());
        GlassesCaptureEvents.drainForTest();
        host.events.clear();
        host.argsList.clear();
        enqueueAction(player, 99L, GlassesWidgetInputMessage.ACTIVATE, GlassesSurfaceType.GLOBAL, field.getId());
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "text fields are submitted, not activated as buttons");
    }

    @Test
    void perPlayerPerSecondCapAndSharedTickLimiterBothApply() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        host.getGlobalSurface()
            .addButton(0, 0, 100, 100, "OK", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP first = playerWithTerminal(99L);
        EntityPlayerMP second = playerWithTerminal(99L);
        startCapture(host, first, 99L);
        startCapture(host, second, 99L);
        host.events.clear();

        Config.glassesMaxWidgetInputsPerSecond = 1;
        enqueueClick(first, 99L, 5, 5);
        enqueueClick(first, 99L, 5, 5);
        enqueueClick(second, 99L, 5, 5);
        GlassesCaptureEvents.drainForTest();
        assertEquals(2, host.events.size(), "each player gets one action per second");

        Config.glassesInputEventsPerTick = 1;
        Config.glassesMaxWidgetInputsPerSecond = 100;
        GlassesCaptureEvents.resetForTest();
        host.events.clear();
        GlassesCaptureEvents
            .enqueue(first, new GlassesCaptureMessage(99L, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        enqueueClick(first, 99L, 5, 5);
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_capture"), host.events);
        GlassesCaptureEvents.drainForTest();
        assertEquals(java.util.Arrays.asList("glasses_capture", "glasses_widget_click"), host.events);
    }

    @Test
    void stateMessagesAreBroadcastForActiveFocusAndText() throws Exception {
        Field channelField = GlassesNetwork.class.getDeclaredField("channel");
        channelField.setAccessible(true);
        Object originalChannel = channelField.get(null);
        SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
        List<IMessage> sent = new ArrayList<>();
        doAnswer(invocation -> {
            sent.add(invocation.getArgument(0));
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
        channelField.set(null, channel);
        try {
            WidgetHost host = new WidgetHost(99L);
            ButtonObject button = host.getGlobalSurface()
                .addButton(0, 0, 20, 10, "OK", null);
            TextFieldObject field = host.getGlobalSurface()
                .addTextField(30, 0, 20, 10, "", 8, null);
            GlassesHostRegistry.register(host);
            EntityPlayerMP player = playerWithTerminal(99L);
            player.playerNetServerHandler = mock(NetHandlerPlayServer.class);
            startCapture(host, player, 99L);
            sent.clear();

            enqueueClick(player, 99L, 5, 5);
            GlassesCaptureEvents.drainForTest();
            assertEquals(1, sent.size());
            GlassesWidgetStateMessage active = (GlassesWidgetStateMessage) sent.get(0);
            assertEquals(GlassesWidgetStateMessage.ACTIVE, active.getAction());
            assertEquals(button.getId(), active.getWidgetId());
            assertTrue(active.isActive());

            sent.clear();
            enqueueClick(player, 99L, 35, 5);
            GlassesCaptureEvents.drainForTest();
            assertEquals(2, sent.size());
            assertTrue(
                sent.stream()
                    .anyMatch(
                        message -> message instanceof GlassesWidgetStateMessage
                            && ((GlassesWidgetStateMessage) message).getAction() == GlassesWidgetStateMessage.ACTIVE));
            assertTrue(
                sent.stream()
                    .anyMatch(
                        message -> message instanceof GlassesWidgetStateMessage
                            && ((GlassesWidgetStateMessage) message).getAction() == GlassesWidgetStateMessage.FOCUS
                            && ((GlassesWidgetStateMessage) message).getWidgetId() == field.getId()));

            sent.clear();
            enqueueText(player, 99L, GlassesSurfaceType.GLOBAL, field.getId(), "typed");
            GlassesCaptureEvents.drainForTest();
            assertEquals(1, sent.size());
            GlassesWidgetStateMessage text = (GlassesWidgetStateMessage) sent.get(0);
            assertEquals(GlassesWidgetStateMessage.TEXT, text.getAction());
            assertEquals("typed", text.getText());

            sent.clear();
            enqueueAction(player, 99L, GlassesWidgetInputMessage.RELEASE, GlassesSurfaceType.GLOBAL, field.getId());
            GlassesCaptureEvents.drainForTest();
            assertEquals(1, sent.size());
            GlassesWidgetStateMessage released = (GlassesWidgetStateMessage) sent.get(0);
            assertEquals(GlassesWidgetStateMessage.ACTIVE, released.getAction());
            assertEquals(false, released.isActive());
        } finally {
            channelField.set(null, originalChannel);
        }
    }

    @Test
    void stopAndWidgetRemovalClearTransientWidgetState() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        TextFieldObject field = host.getGlobalSurface()
            .addTextField(0, 0, 20, 10, "", 8, null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        startCapture(host, player, 99L);

        enqueueClick(player, 99L, 5, 5);
        GlassesCaptureEvents.drainForTest();
        assertEquals(
            field.getId(),
            host.getWidgetFocus(player)
                .getWidgetId());
        assertEquals(
            field.getId(),
            host.getActiveWidget(player)
                .getWidgetId());

        assertTrue(
            host.getGlobalSurface()
                .remove(field.getId()));
        assertNull(host.getWidgetFocus(player));
        assertNull(host.getActiveWidget(player));

        ButtonObject button = host.getGlobalSurface()
            .addButton(0, 0, 20, 10, "OK", null);
        enqueueAction(player, 99L, GlassesWidgetInputMessage.FOCUS, GlassesSurfaceType.GLOBAL, button.getId());
        GlassesCaptureEvents.drainForTest();
        assertEquals(
            button.getId(),
            host.getWidgetFocus(player)
                .getWidgetId());
        host.events.clear();

        GlassesCaptureEvents
            .enqueue(player, new GlassesCaptureMessage(99L, GlassesCaptureMessage.CAPTURE_STOP, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        assertNull(host.getWidgetFocus(player));
        assertNull(host.getActiveWidget(player));
        assertTrue(!host.isWidgetCaptureActive(player));

        host.events.clear();
        enqueueClick(player, 99L, 5, 5);
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "widget input after CAPTURE_STOP is dropped");
    }

    private static void startCapture(WidgetHost host, EntityPlayerMP player, long terminalId) {
        GlassesCaptureEvents.enqueue(
            player,
            new GlassesCaptureMessage(terminalId, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        host.events.clear();
        host.argsList.clear();
    }

    private static void enqueueClick(EntityPlayerMP player, long terminalId, int x, int y) {
        GlassesWidgetEvents.enqueue(
            player,
            new GlassesWidgetInputMessage(
                terminalId,
                GlassesWidgetInputMessage.CLICK,
                GlassesSurfaceType.GLOBAL,
                0,
                x,
                y,
                1,
                ""));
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
        private boolean acceptsUser = true;

        private WidgetHost(long terminalId) {
            this.state = new GlassesHostState(terminalId);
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
            return state.getSurfaces(player);
        }

        @Override
        public boolean acceptsUser(EntityPlayerMP player) {
            return acceptsUser;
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
        public void clearWidgetState() {
            state.clearWidgetState();
        }

        @Override
        public void queueInput(String event, Object[] args) {
            events.add(event);
            argsList.add(args);
        }

        @Override
        public List<EntityPlayerMP> getUsers() {
            return java.util.Collections.emptyList();
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
