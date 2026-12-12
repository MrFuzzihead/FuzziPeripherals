package com.mrfuzzihead.fuzziperipherals.api.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;

import dan200.computercraft.api.peripheral.IComputerAccess;

class DisplayHostTest {

    @Test
    void defaultsUseSurfaceAsGlobalAndExposeOnlyGlobal() {
        GlassesSurface surface = new GlassesSurface(7L);
        TestHost host = new TestHost(7L, surface, null);
        EntityPlayerMP player = mock(EntityPlayerMP.class);

        assertSame(surface, host.getGlobalSurface());
        assertNull(host.getPrivateSurface(player));

        List<GlassesSurface> surfaces = host.getSurfaces(player);
        assertEquals(1, surfaces.size());
        assertSame(surface, surfaces.get(0));
    }

    @Test
    void getSurfacesListsGlobalBeforePrivate() {
        GlassesSurface global = new GlassesSurface(7L, GlassesSurfaceType.GLOBAL, null);
        GlassesSurface privateSurface = new GlassesSurface(7L, GlassesSurfaceType.PRIVATE, java.util.UUID.randomUUID());
        TestHost host = new TestHost(7L, global, privateSurface);

        List<GlassesSurface> surfaces = host.getSurfaces(mock(EntityPlayerMP.class));
        assertEquals(2, surfaces.size());
        assertSame(global, surfaces.get(0));
        assertSame(privateSurface, surfaces.get(1));
    }

    @Test
    void lifecycleHooksAreNoOpsByDefault() {
        TestHost host = new TestHost(1L, new GlassesSurface(1L), null);
        IComputerAccess computer = mock(IComputerAccess.class);
        EntityPlayerMP player = mock(EntityPlayerMP.class);

        host.addComputer(computer);
        host.addComputer(null);
        host.removeComputer(computer);
        host.removeComputer(null);
        host.onUserAttached(player);
        host.onUserDetached(player);
        host.onUserAttached(null);
        host.onUserDetached(null);
    }

    @Test
    void surfaceTypesAreGlobalThenPrivate() {
        assertEquals(0, GlassesSurfaceType.GLOBAL.ordinal());
        assertEquals(1, GlassesSurfaceType.PRIVATE.ordinal());
        assertEquals(GlassesSurfaceType.PRIVATE, GlassesSurfaceType.valueOf("PRIVATE"));
        assertEquals(GlassesSurfaceType.GLOBAL, GlassesSurfaceType.valueOf("GLOBAL"));
    }

    @Test
    void typedSnapshotDefaultsNullTypeToGlobalAndCopiesObjects() {
        List<GlassesObjectEntry> objects = new ArrayList<>();
        objects.add(
            new GlassesObjectEntry(
                GlassesObjectEntry.TEXT,
                1,
                0,
                true,
                0xFFFFFF,
                1.0F,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                "text",
                null,
                0));
        GlassesTypedSnapshot snapshot = new GlassesTypedSnapshot(5L, null, 3, objects);
        objects.clear();

        assertEquals(5L, snapshot.terminalId);
        assertEquals(GlassesSurfaceType.GLOBAL, snapshot.surfaceType);
        assertEquals(3, snapshot.revision);
        assertEquals(1, snapshot.objects.size());
        assertEquals("text", snapshot.objects.get(0).text);
        assertThrows(UnsupportedOperationException.class, () -> snapshot.objects.clear());
    }

    private static final class TestHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface global;
        private final GlassesSurface privateSurface;

        private TestHost(long terminalId, GlassesSurface global, GlassesSurface privateSurface) {
            this.terminalId = terminalId;
            this.global = global;
            this.privateSurface = privateSurface;
        }

        @Override
        public long getTerminalId() {
            return terminalId;
        }

        @Override
        public GlassesSurface getSurface() {
            return global;
        }

        @Override
        public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
            return privateSurface;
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
