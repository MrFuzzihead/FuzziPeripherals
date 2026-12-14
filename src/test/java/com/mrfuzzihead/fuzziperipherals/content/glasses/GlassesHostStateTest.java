package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;

class GlassesHostStateTest {

    @Test
    void globalSurfaceUsesTheTerminalAndIsReused() {
        GlassesHostState state = new GlassesHostState(12L);

        GlassesSurface surface = state.getGlobalSurface();

        assertEquals(12L, surface.getTerminalId());
        assertTrue(surface == state.getGlobalSurface());
    }

    @Test
    void settingTerminalClearsSurfacesMessagesAndHud() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        state.getGlobalSurface()
            .addText(1, 1, "old", null);
        state.addMessage("msg", 0xFFFFFF, 1.0F, 3);
        state.setHudBackground(0x101010, 0.4F);
        state.setHudVisible(true);
        GlassesSurface oldGlobal = state.getGlobalSurface();

        state.setTerminalId(13L);

        assertEquals(13L, state.getTerminalId());
        assertNotSame(oldGlobal, state.getGlobalSurface());
        assertTrue(
            state.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertTrue(
            state.getMessages()
                .isEmpty());
        assertEquals(0, state.getHudBackground());
        assertFalse(state.isHudVisible());
    }

    @Test
    void resetForcesANewSurfaceEvenForTheSameTerminal() throws Exception {
        GlassesHostState state = new GlassesHostState(12L);
        state.getGlobalSurface()
            .addText(1, 1, "old", null);
        state.reset(12L, 7);

        assertTrue(
            state.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertEquals(
            12L,
            state.getGlobalSurface()
                .getTerminalId());
        assertEquals(7, state.getRevision());
    }

    @Test
    void privateSurfacesAreKeyedByOwnerAndOrderedAfterTheGlobal() {
        GlassesHostState state = new GlassesHostState(12L);
        EntityPlayerMP first = player(UUID.randomUUID());
        EntityPlayerMP second = player(UUID.randomUUID());

        GlassesSurface privateFirst = state.getPrivateSurface(first);
        assertEquals(12L, privateFirst.getTerminalId());
        assertTrue(privateFirst == state.getPrivateSurface(first));
        assertNotSame(privateFirst, state.getPrivateSurface(second));

        List<GlassesSurface> surfaces = state.getSurfaces(first);
        assertEquals(2, surfaces.size());
        assertTrue(state.getGlobalSurface() == surfaces.get(0));
        assertTrue(privateFirst == surfaces.get(1));
    }

    @Test
    void messagesAndHudFollowTheConfiguredContract() {
        GlassesHostState state = new GlassesHostState(12L);

        int id = state.addMessage("hello", 0x112233, 0.5F, 42);
        assertTrue(id > 0);
        List<GlassesMessage> messages = state.getMessages();
        assertEquals(1, messages.size());
        assertEquals("hello", messages.get(0).text);
        assertEquals(42, messages.get(0).createdTick);
        assertEquals(1, state.getMessageRevision());

        state.clearMessages();
        assertTrue(
            state.getMessages()
                .isEmpty());
        assertEquals(2, state.getMessageRevision());

        state.setHudBackground(0xABCDEF, 2.0F);
        assertEquals(0xABCDEF, state.getHudBackground());
        assertEquals(1.0F, state.getHudBackgroundAlpha());
        state.setHudVisible(true);
        assertTrue(state.isHudVisible());

        state.resetPassiveHud();
        assertEquals(0, state.getHudBackground());
        assertFalse(state.isHudVisible());
    }

    @Test
    void revisionIncrementsAndClearStateResetsIt() {
        GlassesHostState state = new GlassesHostState(12L);
        assertEquals(1, state.nextRevision());
        assertEquals(2, state.nextRevision());
        assertEquals(2, state.getRevision());

        state.clearState();

        assertEquals(0, state.getRevision());
        assertEquals(12L, state.getTerminalId(), "clearState keeps the terminal; reset changes it");
        assertTrue(
            state.getGlobalSurface()
                .getAllIds()
                .isEmpty());

        state.reset(0L, 0);
        assertEquals(0L, state.getTerminalId());
    }

    private static EntityPlayerMP player(UUID uuid) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        return player;
    }
}
