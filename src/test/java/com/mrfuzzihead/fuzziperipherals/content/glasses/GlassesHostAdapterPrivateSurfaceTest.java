package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;

import dan200.computercraft.api.lua.LuaException;

/**
 * Covers the private-surface authorization path in {@link GlassesHostAdapter}. The adapter resolves players through
 * the {@link MinecraftServer} singleton, so the test installs a mocked server/configuration manager for the duration
 * of each test and restores the original static field afterwards.
 */
class GlassesHostAdapterPrivateSurfaceTest {

    private static final Field SERVER_FIELD = mcServerField();

    private Object originalServer;
    private final GlassesHostAdapter adapter = new GlassesHostAdapter();

    @BeforeEach
    void captureServer() throws Exception {
        originalServer = SERVER_FIELD.get(null);
    }

    @AfterEach
    void restoreServer() throws Exception {
        SERVER_FIELD.set(null, originalServer);
    }

    @Test
    void linkedPlayerReceivesThePrivateSurfaceByBothNames() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        installServer(player);

        GlassesSurface privateSurface = host.getPrivateSurface(player);
        assertSame(privateSurface, adapter.getPrivateSurface(host, "Alice"));
        assertSame(privateSurface, adapter.getSurfaceByName(host, "Alice"));
    }

    @Test
    void playerOnlineButNotLinkedToThisTerminalIsRejected() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L);
        installServer(player);

        LuaException error = assertThrows(LuaException.class, () -> adapter.getPrivateSurface(host, "Alice"));
        assertEquals("Player is not linked to this terminal: Alice", error.getMessage());
    }

    @Test
    void unknownPlayerNameIsRejected() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        installServer(player);

        LuaException error = assertThrows(LuaException.class, () -> adapter.getPrivateSurface(host, "Ghost"));
        assertEquals("Player is not linked to this terminal: Ghost", error.getMessage());
    }

    @Test
    void nullPlayerNameIsRejected() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        installServer(player);

        LuaException error = assertThrows(LuaException.class, () -> adapter.getPrivateSurface(host, null));
        assertEquals("Player is not linked to this terminal: null", error.getMessage());
    }

    @Test
    void missingServerSingletonRejectsEvenALinkedPlayer() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        SERVER_FIELD.set(null, null);

        LuaException error = assertThrows(LuaException.class, () -> adapter.getSurfaceByName(host, "Alice"));
        assertEquals("Player is not linked to this terminal: Alice", error.getMessage());
    }

    @Test
    void adapterReadsGlobalSurfaceGuidUsersAndForwardsSync() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        installServer(player);
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Alice");
        when(player.getGameProfile()).thenReturn(profile);

        assertSame(host.global, adapter.getSurface(host));
        assertSame(host.global, adapter.getGlobalSurface(host));
        assertEquals(TerminalId.format(7L), adapter.getGuid(host));
        assertEquals(Collections.singletonList(profile), adapter.getUsers(host));

        adapter.sync(host);
        assertEquals(true, host.synced);
    }

    @Test
    void adapterAddTextAndClearOperateOnTheGlobalSurface() throws Exception {
        FakeHost host = new FakeHost(7L);
        installServer();

        TextObject text = adapter.addText(host, 1, 2, "hello", 0x112233);
        assertSame(text, host.global.getById(text.getId()));
        assertEquals(
            1,
            host.global.getAllIds()
                .size());

        adapter.clear(host);
        assertEquals(
            0,
            host.global.getAllIds()
                .size());
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getCommandSenderName()).thenReturn(name);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        return player;
    }

    private static void installServer(EntityPlayerMP... players) throws Exception {
        MinecraftServer server = mock(MinecraftServer.class);
        ServerConfigurationManager manager = mock(ServerConfigurationManager.class);
        when(server.getConfigurationManager()).thenReturn(manager);

        List<Object> playerEntities = new ArrayList<>();
        Collections.addAll(playerEntities, players);
        setPlayerEntityList(manager, playerEntities);
        SERVER_FIELD.set(null, server);
    }

    private static void setPlayerEntityList(ServerConfigurationManager manager, List<Object> players) {
        try {
            Field field = ServerConfigurationManager.class.getDeclaredField("playerEntityList");
            field.setAccessible(true);
            field.set(manager, players);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not install the mocked player list", e);
        }
    }

    private static Field mcServerField() {
        try {
            Field field = MinecraftServer.class.getDeclaredField("mcServer");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not resolve MinecraftServer.mcServer", e);
        }
    }

    /** Minimal DisplayHost that stores a global surface and a per-test private surface. */
    private static final class FakeHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface global;
        private final GlassesSurface privateSurface;
        private final List<EntityPlayerMP> users;
        private boolean synced;

        private FakeHost(long terminalId, EntityPlayerMP... users) {
            this.terminalId = terminalId;
            this.global = new GlassesSurface(terminalId, GlassesSurfaceType.GLOBAL, null);
            this.privateSurface = new GlassesSurface(terminalId, GlassesSurfaceType.PRIVATE, UUID.randomUUID());
            this.users = new ArrayList<>();
            Collections.addAll(this.users, users);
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
            return users;
        }

        @Override
        public void sync() {
            synced = true;
        }

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
