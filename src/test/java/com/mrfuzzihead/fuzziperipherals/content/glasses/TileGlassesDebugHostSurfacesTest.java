package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

class TileGlassesDebugHostSurfacesTest {

    @Test
    void globalSurfaceIsGlobalOwnerlessAndStable() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        GlassesSurface global = tile.getGlobalSurface();

        assertEquals(GlassesSurfaceType.GLOBAL, global.getType());
        assertNull(global.getOwner());
        assertEquals(tile.getOrCreateTerminalId(), global.getTerminalId());
        assertSame(global, tile.getGlobalSurface());
        assertSame(global, tile.getSurface());
    }

    @Test
    void privateSurfaceIsPerPlayerOwnerScoped() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        EntityPlayerMP first = player(firstId);
        EntityPlayerMP second = player(secondId);

        assertNull(tile.getPrivateSurface(null));

        GlassesSurface firstSurface = tile.getPrivateSurface(first);
        GlassesSurface secondSurface = tile.getPrivateSurface(second);
        assertNotSame(firstSurface, secondSurface);
        assertSame(firstSurface, tile.getPrivateSurface(first));

        assertEquals(GlassesSurfaceType.PRIVATE, firstSurface.getType());
        assertEquals(firstId, firstSurface.getOwner());
        assertEquals(tile.getOrCreateTerminalId(), firstSurface.getTerminalId());
        assertEquals(GlassesSurfaceType.PRIVATE, secondSurface.getType());
        assertEquals(secondId, secondSurface.getOwner());
        assertNotSame(tile.getGlobalSurface(), firstSurface);
    }

    @Test
    void getSurfacesAddsPrivateContentOnlyForAPlayer() {
        TileGlassesDebugHost tile = new TileGlassesDebugHost();
        EntityPlayerMP player = player(UUID.randomUUID());

        List<GlassesSurface> withoutPlayer = tile.getSurfaces(null);
        assertEquals(1, withoutPlayer.size());
        assertSame(tile.getGlobalSurface(), withoutPlayer.get(0));

        List<GlassesSurface> withPlayer = tile.getSurfaces(player);
        assertEquals(2, withPlayer.size());
        assertSame(tile.getGlobalSurface(), withPlayer.get(0));
        assertSame(tile.getPrivateSurface(player), withPlayer.get(1));
        assertEquals(
            GlassesSurfaceType.PRIVATE,
            withPlayer.get(1)
                .getType());
    }

    private static EntityPlayerMP player(UUID uuid) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        return player;
    }
}
