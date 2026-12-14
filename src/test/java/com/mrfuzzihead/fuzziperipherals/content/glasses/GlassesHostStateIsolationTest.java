package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesClearMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesMessageSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;

/** Surface, private, message and HUD isolation plus snapshot dispatch for {@link GlassesHostState}. */
class GlassesHostStateIsolationTest {

    private static final Field CHANNEL_FIELD = networkChannelField();
    private Object originalChannel;
    private SimpleNetworkWrapper channel;

    @BeforeEach
    void installMockChannel() throws Exception {
        originalChannel = CHANNEL_FIELD.get(null);
        channel = mock(SimpleNetworkWrapper.class);
        CHANNEL_FIELD.set(null, channel);
    }

    @AfterEach
    void restoreChannel() throws Exception {
        CHANNEL_FIELD.set(null, originalChannel);
    }

    @Test
    void privateSurfacesAreIsolatedPerPlayerAndClearedOnTerminalChange() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP first = player("Alice");
        EntityPlayerMP second = player("Bob");

        GlassesSurface firstPrivate = state.getPrivateSurface(first);
        GlassesSurface secondPrivate = state.getPrivateSurface(second);
        firstPrivate.addText(1, 1, "alice", null);

        assertNotSame(firstPrivate, secondPrivate);
        assertEquals(12L, firstPrivate.getTerminalId());
        assertEquals(12L, secondPrivate.getTerminalId());
        assertEquals(first.getUniqueID(), firstPrivate.getOwner());
        assertEquals(second.getUniqueID(), secondPrivate.getOwner());
        assertTrue(
            secondPrivate.getAllIds()
                .isEmpty());
        assertTrue(
            state.getGlobalSurface()
                .getAllIds()
                .isEmpty());

        state.setTerminalId(13L);

        GlassesSurface replaced = state.getPrivateSurface(first);
        assertNotSame(firstPrivate, replaced);
        assertEquals(13L, replaced.getTerminalId());
        assertTrue(
            replaced.getAllIds()
                .isEmpty());
        assertTrue(
            state.getPrivateSurface(second)
                .getAllIds()
                .isEmpty());
    }

    @Test
    void nullPlayerOrNullUuidHasNoPrivateSurface() {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP noUuid = mock(EntityPlayerMP.class);
        when(noUuid.getUniqueID()).thenReturn(null);

        assertNull(state.getPrivateSurface(null));
        assertNull(state.getPrivateSurface(noUuid));
        assertEquals(
            1,
            state.getSurfaces(null)
                .size());
        assertEquals(
            1,
            state.getSurfaces(noUuid)
                .size());
        assertSame(
            state.getGlobalSurface(),
            state.getSurfaces(null)
                .get(0));
        assertSame(
            state.getGlobalSurface(),
            state.getSurfaces(noUuid)
                .get(0));
    }

    @Test
    void settingTheSameTerminalIsANoOpAndADifferentTerminalClearsEverything() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP player = player("Alice");
        GlassesSurface global = state.getGlobalSurface();
        global.addText(1, 1, "global", null);
        GlassesSurface privateSurface = state.getPrivateSurface(player);
        privateSurface.addText(2, 2, "private", null);
        state.addMessage("msg", 0x112233, 0.5F, 7);
        state.setHudBackground(0x445566, 0.6F);
        state.setHudVisible(true);
        state.setRevision(9);

        state.setTerminalId(12L);

        assertSame(global, state.getGlobalSurface());
        assertSame(privateSurface, state.getPrivateSurface(player));
        assertEquals(
            1,
            state.getGlobalSurface()
                .getAllIds()
                .size());
        assertEquals(
            1,
            state.getPrivateSurface(player)
                .getAllIds()
                .size());
        assertEquals(
            1,
            state.getMessages()
                .size());
        assertEquals(0x445566, state.getHudBackground());
        assertTrue(state.isHudVisible());
        assertEquals(9, state.getRevision());

        state.setTerminalId(13L);

        assertEquals(13L, state.getTerminalId());
        assertNotSame(global, state.getGlobalSurface());
        assertNotSame(privateSurface, state.getPrivateSurface(player));
        assertEquals(0, state.getRevision());
        assertTrue(
            state.getMessages()
                .isEmpty());
        assertEquals(0, state.getHudBackground());
        assertEquals(0.0F, state.getHudBackgroundAlpha());
        assertFalse(state.isHudVisible());
    }

    @Test
    void resetPassiveHudClearsMessagesAndHudButPreservesBothSurfaces() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP player = player("Alice");
        GlassesSurface global = state.getGlobalSurface();
        global.addText(1, 1, "global", null);
        GlassesSurface privateSurface = state.getPrivateSurface(player);
        privateSurface.addText(2, 2, "private", null);
        state.addMessage("msg", 0x112233, 0.5F, 7);
        state.setHudBackground(0x445566, 0.6F);
        state.setHudVisible(true);

        state.resetPassiveHud();

        assertSame(global, state.getGlobalSurface());
        assertSame(privateSurface, state.getPrivateSurface(player));
        assertEquals(
            1,
            state.getGlobalSurface()
                .getAllIds()
                .size());
        assertEquals(
            1,
            state.getPrivateSurface(player)
                .getAllIds()
                .size());
        assertTrue(
            state.getMessages()
                .isEmpty());
        assertEquals(0, state.getHudBackground());
        assertEquals(0.0F, state.getHudBackgroundAlpha());
        assertFalse(state.isHudVisible());
    }

    @Test
    void clearStateKeepsTheTerminalAndClearsSurfacesMessagesHudAndRevision() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP player = player("Alice");
        state.getGlobalSurface()
            .addText(1, 1, "global", null);
        GlassesSurface privateSurface = state.getPrivateSurface(player);
        privateSurface.addText(2, 2, "private", null);
        state.addMessage("msg", 0x112233, 0.5F, 7);
        state.setHudBackground(0x445566, 0.6F);
        state.setHudVisible(true);
        state.nextRevision();

        state.clearState();

        assertEquals(12L, state.getTerminalId());
        assertEquals(0, state.getRevision());
        assertNotSame(privateSurface, state.getPrivateSurface(player));
        assertTrue(
            state.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            state.getPrivateSurface(player)
                .getAllIds()
                .isEmpty());
        assertTrue(
            state.getMessages()
                .isEmpty());
        assertEquals(0, state.getHudBackground());
        assertEquals(0.0F, state.getHudBackgroundAlpha());
        assertFalse(state.isHudVisible());
    }

    @Test
    void hudBackgroundMasksColorAndClampsAlpha() {
        GlassesHostState state = new GlassesHostState(12L);

        state.setHudBackground(0xFF112233, 2.0F);
        assertEquals(0x112233, state.getHudBackground());
        assertEquals(1.0F, state.getHudBackgroundAlpha());

        state.setHudBackground(0x445566, -3.0F);
        assertEquals(0x445566, state.getHudBackground());
        assertEquals(0.0F, state.getHudBackgroundAlpha());

        state.setHudVisible(true);
        assertTrue(state.isHudVisible());
        state.setHudVisible(false);
        assertFalse(state.isHudVisible());
    }

    @Test
    void messageQueuesAndRevisionsAreIsolatedBetweenStates() {
        GlassesHostState first = new GlassesHostState(12L);
        GlassesHostState second = new GlassesHostState(13L);

        int firstId = first.addMessage("one", 0x112233, 1.0F, 1);
        int secondId = second.addMessage("two", 0x445566, 0.5F, 2);

        assertTrue(firstId > 0);
        assertTrue(secondId > 0);
        assertEquals(
            1,
            first.getMessages()
                .size());
        assertEquals(
            "one",
            first.getMessages()
                .get(0).text);
        assertEquals(
            1,
            second.getMessages()
                .size());
        assertEquals(
            "two",
            second.getMessages()
                .get(0).text);
        assertEquals(1, first.getMessageRevision());
        assertEquals(1, second.getMessageRevision());

        first.clearMessages();
        assertTrue(
            first.getMessages()
                .isEmpty());
        assertEquals(2, first.getMessageRevision());
        assertEquals(
            1,
            second.getMessages()
                .size());
        assertEquals(1, second.getMessageRevision());

        assertEquals(0, first.addMessage("", 0, 0.0F, 0));
        assertEquals(0, first.addMessage(null, 0, 0.0F, 0));
        assertEquals(2, first.getMessageRevision());
    }

    @Test
    void snapshotDispatchSendsGlobalPrivateMessagesAndHudWithRevisions() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP player = netPlayer("Alice");
        state.getGlobalSurface()
            .addText(1, 1, "global", null);
        state.getPrivateSurface(player)
            .addText(2, 2, "private", null);
        state.addMessage("hello", 0x112233, 0.5F, 5);
        state.setHudBackground(0x445566, 0.5F);
        state.setHudVisible(true);

        List<IMessage> sent = new ArrayList<>();
        doAnswer(invocation -> {
            sent.add(invocation.getArgument(0));
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));

        state.sendSnapshot(player);

        assertEquals(5, sent.size());
        GlassesTypedSnapshotMessage global = (GlassesTypedSnapshotMessage) sent.get(0);
        assertEquals(12L, global.getTerminalId());
        assertEquals(0, global.getSurfaceType());
        assertEquals(1, global.getRevision(), "the host revision increments once per global snapshot");
        GlassesTypedSnapshotMessage privateMessage = (GlassesTypedSnapshotMessage) sent.get(1);
        assertEquals(12L, privateMessage.getTerminalId());
        assertEquals(1, privateMessage.getSurfaceType());
        assertEquals(1, privateMessage.getRevision(), "private surfaces keep their own revision counter");
        GlassesMessageSnapshotMessage messages = (GlassesMessageSnapshotMessage) sent.get(2);
        assertEquals(12L, messages.getTerminalId());
        assertEquals(1, messages.getRevision());
        assertEquals(
            1,
            messages.getMessages()
                .size());
        assertEquals(
            "hello",
            messages.getMessages()
                .get(0)
                .getText());
        GlassesHudConfigMessage background = (GlassesHudConfigMessage) sent.get(3);
        assertEquals(GlassesHudConfigMessage.BACKGROUND, background.getType());
        assertEquals(12L, background.getTerminalId());
        assertEquals(0x445566, background.getColor());
        assertEquals(128, background.getAlpha());
        GlassesHudConfigMessage visible = (GlassesHudConfigMessage) sent.get(4);
        assertEquals(GlassesHudConfigMessage.VISIBLE, visible.getType());
        assertEquals(12L, visible.getTerminalId());
        assertEquals(1, visible.getValue());
        assertEquals(1, state.getRevision());

        sent.clear();
        state.sendSnapshot(player);
        assertEquals(5, sent.size());
        assertEquals(2, ((GlassesTypedSnapshotMessage) sent.get(0)).getRevision());
        assertEquals(2, ((GlassesTypedSnapshotMessage) sent.get(1)).getRevision());
        assertEquals(1, ((GlassesMessageSnapshotMessage) sent.get(2)).getRevision());
        assertEquals(2, state.getRevision());
    }

    @Test
    void snapshotAndHudDispatchGuardMissingSessionPlayerOrNetworkHandler() {
        GlassesHostState noSession = new GlassesHostState(0L);
        EntityPlayerMP player = netPlayer("Alice");
        noSession.setHudVisible(true);
        noSession.sendSnapshot(player);
        noSession.sendHudConfig(player);
        noSession.sendClear(player);
        assertEquals(0, noSession.getRevision(), "no session means no dispatch and no revision bump");

        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP detached = mock(EntityPlayerMP.class);
        when(detached.getUniqueID()).thenReturn(UUID.randomUUID());
        state.sendSnapshot(null);
        state.sendHudConfig(null);
        state.sendClear(null);
        state.sendSnapshot(detached);
        state.sendHudConfig(detached);
        state.sendClear(detached);
        assertEquals(0, state.getRevision(), "players without a network handler cannot receive packets");
        verify(channel, never()).sendTo(any(IMessage.class), any(EntityPlayerMP.class));
    }

    @Test
    void snapshotFallsBackToClearWhenSurfaceDispatchThrows() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP player = netPlayer("Alice");
        state.getGlobalSurface()
            .addText(1, 1, "global", null);
        state.addMessage("hello", 0x112233, 0.5F, 5);
        boolean[] failFirstTyped = { true };
        List<IMessage> sent = new ArrayList<>();
        doAnswer(invocation -> {
            IMessage message = invocation.getArgument(0);
            sent.add(message);
            if (message instanceof GlassesTypedSnapshotMessage && failFirstTyped[0]) {
                failFirstTyped[0] = false;
                throw new RuntimeException("dispatch failed");
            }
            return null;
        }).when(channel)
            .sendTo(any(IMessage.class), any(EntityPlayerMP.class));

        state.sendSnapshot(player);

        assertEquals(6, sent.size());
        assertTrue(sent.get(0) instanceof GlassesTypedSnapshotMessage);
        assertTrue(sent.get(1) instanceof GlassesClearMessage);
        assertEquals(12L, ((GlassesClearMessage) sent.get(1)).getTerminalId());
        assertTrue(sent.get(2) instanceof GlassesTypedSnapshotMessage);
        assertTrue(sent.get(3) instanceof GlassesMessageSnapshotMessage);
        assertTrue(sent.get(4) instanceof GlassesHudConfigMessage);
        assertTrue(sent.get(5) instanceof GlassesHudConfigMessage);
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        return player;
    }

    private static EntityPlayerMP netPlayer(String name) {
        EntityPlayerMP player = player(name);
        player.playerNetServerHandler = mock(net.minecraft.network.NetHandlerPlayServer.class);
        return player;
    }

    private static Field networkChannelField() {
        try {
            Field field = GlassesNetwork.class.getDeclaredField("channel");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve GlassesNetwork.channel", e);
        }
    }
}
