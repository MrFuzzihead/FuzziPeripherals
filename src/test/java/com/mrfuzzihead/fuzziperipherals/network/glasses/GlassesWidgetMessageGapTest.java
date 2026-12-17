package com.mrfuzzihead.fuzziperipherals.network.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/** W3b wire bounds, malformed text, handler forwarding and network send helpers. */
class GlassesWidgetMessageGapTest {

    private int oldTextLength;
    private int oldInputBytes;
    private int oldMaxId;
    private int oldMaxComposed;
    private boolean oldEnabled;
    private int oldInputsPerTick;

    @BeforeEach
    void captureConfig() {
        oldTextLength = Config.glassesMaxWidgetTextLength;
        oldInputBytes = Config.glassesMaxWidgetInputBytes;
        oldMaxId = Config.glassesMaxId;
        oldMaxComposed = Config.glassesMaxComposedCoordinate;
        oldEnabled = Config.glassesWidgetsEnabled;
        oldInputsPerTick = Config.glassesInputEventsPerTick;
    }

    @AfterEach
    void restoreConfig() {
        Config.glassesMaxWidgetTextLength = oldTextLength;
        Config.glassesMaxWidgetInputBytes = oldInputBytes;
        Config.glassesMaxId = oldMaxId;
        Config.glassesMaxComposedCoordinate = oldMaxComposed;
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesInputEventsPerTick = oldInputsPerTick;
    }

    @Test
    void widgetInputAcceptsExactFieldBoundariesAndEveryAction() {
        Config.glassesMaxId = 5;
        Config.glassesMaxComposedCoordinate = 100;
        Config.glassesMaxWidgetTextLength = 4;
        Config.glassesMaxWidgetInputBytes = 16;
        String emoji = "\uD83D\uDE00";
        for (int action = 1; action <= 7; action++) {
            GlassesWidgetInputMessage message = new GlassesWidgetInputMessage(
                42L,
                action,
                GlassesSurfaceType.PRIVATE,
                action == 1 ? 0 : 5,
                action == 2 ? -100 : 100,
                action == 2 ? -100 : 100,
                action - 2,
                emoji);
            ByteBuf buffer = Unpooled.buffer();
            message.toBytes(buffer);
            GlassesWidgetInputMessage decoded = new GlassesWidgetInputMessage();
            decoded.fromBytes(buffer);
            assertEquals(42L, decoded.getTerminalId());
            assertEquals(action, decoded.getAction());
            assertEquals(GlassesSurfaceType.PRIVATE, decoded.getSurfaceType());
            assertEquals(action == 1 ? 0 : 5, decoded.getWidgetId());
            assertEquals(action == 2 ? -100 : 100, decoded.getMouseX());
            assertEquals(action == 2 ? -100 : 100, decoded.getMouseY());
            assertEquals(action - 2, decoded.getButton());
            assertEquals(emoji, decoded.getText());
        }
        for (int button = -1; button <= 7; button++) {
            GlassesWidgetInputMessage decoded = decodeInput(
                1L,
                1,
                0,
                0,
                0,
                0,
                button,
                "".getBytes(StandardCharsets.UTF_8));
            assertEquals(button, decoded.getButton());
        }
        GlassesWidgetInputMessage defaults = new GlassesWidgetInputMessage(1L, 1, null, 0, 0, 0, 0, null);
        ByteBuf nullBuffer = Unpooled.buffer();
        defaults.toBytes(nullBuffer);
        GlassesWidgetInputMessage decodedDefaults = new GlassesWidgetInputMessage();
        decodedDefaults.fromBytes(nullBuffer);
        assertEquals(GlassesSurfaceType.GLOBAL, decodedDefaults.getSurfaceType());
        assertEquals("", decodedDefaults.getText());

        Config.glassesMaxWidgetInputBytes = 4;
        Config.glassesMaxWidgetTextLength = 1;
        GlassesWidgetInputMessage oneEmoji = decodeInput(1L, 1, 0, 0, 0, 0, 0, emoji.getBytes(StandardCharsets.UTF_8));
        assertEquals(emoji, oneEmoji.getText());
    }

    @Test
    void widgetInputRejectsEveryOutOfBoundsFieldAndMalformedText() {
        Config.glassesMaxId = 5;
        Config.glassesMaxComposedCoordinate = 100;
        Config.glassesMaxWidgetTextLength = 4;
        Config.glassesMaxWidgetInputBytes = 16;
        byte[] empty = new byte[0];
        assertThrows(IllegalArgumentException.class, () -> decodeInput(0L, 1, 0, 0, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(-1L, 1, 0, 0, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 0, 0, 0, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 8, 0, 0, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, -1, 0, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 2, 0, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, -1, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 6, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 0, 101, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 0, -101, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 0, 0, 101, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 0, 0, -101, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 0, 0, 0, -2, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeInput(1L, 1, 0, 0, 0, 0, 8, empty));

        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesWidgetInputMessage().fromBytes(rawInput(1L, 1, 0, 0, 0, 0, 0, -1, empty)));
        Config.glassesMaxWidgetInputBytes = 4;
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeInput(1L, 1, 0, 0, 0, 0, 0, "abcde".getBytes(StandardCharsets.UTF_8)));
        Config.glassesMaxWidgetInputBytes = 100;
        Config.glassesMaxWidgetTextLength = 1;
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeInput(1L, 1, 0, 0, 0, 0, 0, "abcde".getBytes(StandardCharsets.UTF_8)));

        ByteBuf shortText = Unpooled.buffer();
        shortText.writeLong(1L);
        shortText.writeByte(1);
        shortText.writeByte(0);
        shortText.writeInt(0);
        shortText.writeInt(0);
        shortText.writeInt(0);
        shortText.writeInt(0);
        shortText.writeInt(3);
        shortText.writeByte('a');
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetInputMessage().fromBytes(shortText));

        Config.glassesMaxWidgetInputBytes = 100;
        Config.glassesMaxWidgetTextLength = 8;
        for (byte[] bad : malformedText()) {
            assertThrows(
                IllegalArgumentException.class,
                () -> decodeInput(1L, 1, 0, 0, 0, 0, 0, bad),
                "input text bytes should be rejected");
        }
        Config.glassesMaxWidgetTextLength = 1;
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeInput(1L, 1, 0, 0, 0, 0, 0, "\uD83D\uDE00\uD83D\uDE00".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void widgetInputIgnoresTrailingBytesAndRoundTripsEmptyText() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesWidgetInputMessage(7L, GlassesWidgetInputMessage.BLUR, GlassesSurfaceType.PRIVATE, 0, 0, 0, 0, null)
            .toBytes(buffer);
        buffer.writeInt(0xDEADBEEF);
        GlassesWidgetInputMessage decoded = new GlassesWidgetInputMessage();
        decoded.fromBytes(buffer);
        assertEquals(7L, decoded.getTerminalId());
        assertEquals(GlassesWidgetInputMessage.BLUR, decoded.getAction());
        assertEquals(GlassesSurfaceType.PRIVATE, decoded.getSurfaceType());
        assertEquals("", decoded.getText());
    }

    @Test
    void widgetStateAcceptsExactFieldBoundariesAndEveryAction() {
        Config.glassesMaxId = 5;
        Config.glassesMaxWidgetTextLength = 4;
        Config.glassesMaxWidgetInputBytes = 16;
        String emoji = "\uD83D\uDE00";
        for (int action = 1; action <= 4; action++) {
            for (boolean active : new boolean[] { false, true }) {
                GlassesWidgetStateMessage message = new GlassesWidgetStateMessage(
                    9L,
                    action,
                    GlassesSurfaceType.PRIVATE,
                    5,
                    active,
                    emoji);
                ByteBuf buffer = Unpooled.buffer();
                message.toBytes(buffer);
                GlassesWidgetStateMessage decoded = new GlassesWidgetStateMessage();
                decoded.fromBytes(buffer);
                assertEquals(9L, decoded.getTerminalId());
                assertEquals(action, decoded.getAction());
                assertEquals(GlassesSurfaceType.PRIVATE, decoded.getSurfaceType());
                assertEquals(5, decoded.getWidgetId());
                assertEquals(active, decoded.isActive());
                assertEquals(emoji, decoded.getText());
            }
        }
        GlassesWidgetStateMessage defaults = new GlassesWidgetStateMessage(1L, 1, null, 1, false, null);
        ByteBuf buffer = Unpooled.buffer();
        defaults.toBytes(buffer);
        GlassesWidgetStateMessage decoded = new GlassesWidgetStateMessage();
        decoded.fromBytes(buffer);
        assertEquals(GlassesSurfaceType.GLOBAL, decoded.getSurfaceType());
        assertEquals("", decoded.getText());
        assertFalse(decoded.isActive());

        Config.glassesMaxWidgetInputBytes = 4;
        Config.glassesMaxWidgetTextLength = 1;
        ByteBuf oneEmoji = rawState(1L, 3, 0, 1, 0, emoji.getBytes(StandardCharsets.UTF_8));
        GlassesWidgetStateMessage decodedEmoji = new GlassesWidgetStateMessage();
        decodedEmoji.fromBytes(oneEmoji);
        assertEquals(emoji, decodedEmoji.getText());
    }

    @Test
    void widgetStateRejectsEveryOutOfBoundsFieldAndMalformedText() {
        Config.glassesMaxId = 5;
        Config.glassesMaxWidgetTextLength = 4;
        Config.glassesMaxWidgetInputBytes = 16;
        byte[] empty = new byte[0];
        assertThrows(IllegalArgumentException.class, () -> decodeState(0L, 1, 0, 1, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(-1L, 1, 0, 1, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 0, 0, 1, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 5, 0, 1, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, -1, 1, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 2, 1, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 0, 0, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 0, 6, 0, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 0, 1, 2, empty));
        assertThrows(IllegalArgumentException.class, () -> decodeState(1L, 1, 0, 1, 255, empty));
        assertThrows(
            IllegalArgumentException.class,
            () -> new GlassesWidgetStateMessage().fromBytes(rawState(1L, 1, 0, 1, 0, -1, empty)));
        Config.glassesMaxWidgetInputBytes = 4;
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeState(1L, 3, 0, 1, 0, "abcde".getBytes(StandardCharsets.UTF_8)));
        Config.glassesMaxWidgetInputBytes = 100;
        Config.glassesMaxWidgetTextLength = 1;
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeState(1L, 3, 0, 1, 0, "abcde".getBytes(StandardCharsets.UTF_8)));

        ByteBuf shortText = Unpooled.buffer();
        shortText.writeLong(1L);
        shortText.writeByte(3);
        shortText.writeByte(0);
        shortText.writeInt(1);
        shortText.writeByte(0);
        shortText.writeInt(3);
        shortText.writeByte('a');
        assertThrows(IllegalArgumentException.class, () -> new GlassesWidgetStateMessage().fromBytes(shortText));

        Config.glassesMaxWidgetInputBytes = 100;
        Config.glassesMaxWidgetTextLength = 8;
        for (byte[] bad : malformedText()) {
            assertThrows(
                IllegalArgumentException.class,
                () -> decodeState(1L, 3, 0, 1, 0, bad),
                "state text bytes should be rejected");
        }
        Config.glassesMaxWidgetTextLength = 1;
        assertThrows(
            IllegalArgumentException.class,
            () -> decodeState(1L, 3, 0, 1, 0, "\uD83D\uDE00\uD83D\uDE00".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void widgetStateIgnoresTrailingBytes() {
        ByteBuf buffer = Unpooled.buffer();
        new GlassesWidgetStateMessage(7L, GlassesWidgetStateMessage.ACTIVE, GlassesSurfaceType.GLOBAL, 2, true, "")
            .toBytes(buffer);
        buffer.writeLong(123L);
        GlassesWidgetStateMessage decoded = new GlassesWidgetStateMessage();
        decoded.fromBytes(buffer);
        assertEquals(7L, decoded.getTerminalId());
        assertTrue(decoded.isActive());
        assertEquals(2, decoded.getWidgetId());
    }

    @Test
    void networkSendHelpersBuildWidgetMessagesAndIgnoreMissingTargets() throws Exception {
        Field channelField = GlassesNetwork.class.getDeclaredField("channel");
        channelField.setAccessible(true);
        Object original = channelField.get(null);
        SimpleNetworkWrapper channel = mock(SimpleNetworkWrapper.class);
        List<IMessage> clientMessages = new ArrayList<>();
        List<IMessage> serverMessages = new ArrayList<>();
        doAnswer(invocation -> {
            clientMessages.add(invocation.getArgument(0));
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));
        doAnswer(invocation -> {
            serverMessages.add(invocation.getArgument(0));
            return null;
        }).when(channel)
            .sendToServer(any(IMessage.class));
        channelField.set(null, channel);
        try {
            EntityPlayerMP player = mock(EntityPlayerMP.class);
            GlassesNetwork.sendWidgetState(
                player,
                9L,
                GlassesWidgetStateMessage.TEXT,
                GlassesSurfaceType.PRIVATE,
                4,
                true,
                "hello");
            assertEquals(1, clientMessages.size());
            GlassesWidgetStateMessage state = (GlassesWidgetStateMessage) clientMessages.get(0);
            assertEquals(9L, state.getTerminalId());
            assertEquals(GlassesWidgetStateMessage.TEXT, state.getAction());
            assertEquals(GlassesSurfaceType.PRIVATE, state.getSurfaceType());
            assertEquals(4, state.getWidgetId());
            assertTrue(state.isActive());
            assertEquals("hello", state.getText());

            GlassesNetwork
                .sendWidgetState(null, 9L, GlassesWidgetStateMessage.FOCUS, GlassesSurfaceType.GLOBAL, 4, false, "");
            GlassesNetwork
                .sendWidgetState(player, 0L, GlassesWidgetStateMessage.FOCUS, GlassesSurfaceType.GLOBAL, 4, false, "");
            assertEquals(1, clientMessages.size());

            GlassesNetwork
                .sendWidgetInput(9L, GlassesWidgetInputMessage.CLICK, GlassesSurfaceType.PRIVATE, 4, 12, 13, 2, "text");
            assertEquals(1, serverMessages.size());
            GlassesWidgetInputMessage input = (GlassesWidgetInputMessage) serverMessages.get(0);
            assertEquals(9L, input.getTerminalId());
            assertEquals(GlassesWidgetInputMessage.CLICK, input.getAction());
            assertEquals(GlassesSurfaceType.PRIVATE, input.getSurfaceType());
            assertEquals(4, input.getWidgetId());
            assertEquals(12, input.getMouseX());
            assertEquals(13, input.getMouseY());
            assertEquals(2, input.getButton());
            assertEquals("text", input.getText());
        } finally {
            channelField.set(null, original);
        }
    }

    private static byte[][] malformedText() {
        return new byte[][] { { (byte) 0xFF }, { (byte) 0xC3 }, { (byte) 0xED, (byte) 0xA0, (byte) 0x80 }, { 0x00 },
            { 0x01 }, { 0x0A }, { 0x7F }, { (byte) 0xC2, (byte) 0x85 } };
    }

    private static GlassesWidgetInputMessage decodeInput(long terminalId, int action, int surface, int widgetId,
        int mouseX, int mouseY, int button, byte[] text) {
        GlassesWidgetInputMessage decoded = new GlassesWidgetInputMessage();
        decoded.fromBytes(rawInput(terminalId, action, surface, widgetId, mouseX, mouseY, button, text.length, text));
        return decoded;
    }

    private static ByteBuf rawInput(long terminalId, int action, int surface, int widgetId, int mouseX, int mouseY,
        int button, int declaredLength, byte[] text) {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(terminalId);
        buffer.writeByte(action);
        buffer.writeByte(surface);
        buffer.writeInt(widgetId);
        buffer.writeInt(mouseX);
        buffer.writeInt(mouseY);
        buffer.writeInt(button);
        buffer.writeInt(declaredLength);
        buffer.writeBytes(text);
        return buffer;
    }

    private static GlassesWidgetStateMessage decodeState(long terminalId, int action, int surface, int widgetId,
        int activeByte, byte[] text) {
        GlassesWidgetStateMessage decoded = new GlassesWidgetStateMessage();
        decoded.fromBytes(rawState(terminalId, action, surface, widgetId, activeByte, text.length, text));
        return decoded;
    }

    private static ByteBuf rawState(long terminalId, int action, int surface, int widgetId, int activeByte,
        byte[] text) {
        return rawState(terminalId, action, surface, widgetId, activeByte, text.length, text);
    }

    private static ByteBuf rawState(long terminalId, int action, int surface, int widgetId, int activeByte,
        int declaredLength, byte[] text) {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeLong(terminalId);
        buffer.writeByte(action);
        buffer.writeByte(surface);
        buffer.writeInt(widgetId);
        buffer.writeByte(activeByte);
        buffer.writeInt(declaredLength);
        buffer.writeBytes(text);
        return buffer;
    }

}
