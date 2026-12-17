package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.peripheral.IComputerAccess;

/** Guards the W5a separation: no debug-host dependency and no test/internal leak to the Lua surface. */
class GlassesW5aSegregationTest {

    @BeforeEach
    void setUp() {
        AdapterRegistry.clear();
        AdapterRegistry.register(new GlassesHostAdapter());
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @AfterEach
    void tearDown() {
        AdapterRegistry.clear();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void computerHostClassesHaveNoDebugHostDependencyInBytecode() throws Exception {
        for (Class<?> type : new Class<?>[] { GlassesComputerApi.class, GlassesComputerApiFactory.class,
            ComputerGlassesHost.class, ComputerGlassesHosts.class, GlassesHostState.class, GlassesHostAdapter.class }) {
            String bytecode = classResourceText(type);
            assertFalse(
                bytecode.contains("GlassesDebugHost"),
                type.getSimpleName() + " must not depend on the hidden debug host");
            assertFalse(
                bytecode.contains("org/junit") || bytecode.contains("org/mockito") || bytecode.contains("gametest"),
                type.getSimpleName() + " must not reference test classes");
        }
    }

    @Test
    void perComputerApiWorksWithoutAnyDebugHostInstanceOrAdapter() {
        GlassesComputerHostTestSupport.WearerState wearer = GlassesComputerHostTestSupport.wearer(41, 222L, "Alice");
        GlassesWearers.setSource(wearer::source);

        GlassesComputerApi api = new GlassesComputerApi(GlassesComputerHostTestSupport.computer(41));
        api.startup();
        GlassesServerEvents.drainTasksForTest();

        assertTrue(api.getHost() instanceof ComputerGlassesHost);
        assertFalse(TileGlassesDebugHost.class.isInstance(api.getHost()));
        assertTrue(
            api.getHost()
                .isSessionActive());
        assertTrue(
            Arrays.asList(
                AdapterRegistry.peripheralFor(api.getHost(), 2)
                    .getMethodNames())
                .contains("getGuid"));
        assertNotNull(AdapterRegistry.getAdapterSource(api.getHost()));
        assertTrue(GlassesHostRegistry.get(222L) == api.getHost());

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
    }

    @Test
    void luaSurfaceContainsOnlyDocumentedHostMethodsAndNoInternalTestSeams() {
        GlassesComputerApi api = new GlassesComputerApi(GlassesComputerHostTestSupport.computer(41));
        String[] methods = api.getMethodNames();
        for (String expected : new String[] { "sync", "getGuid", "getUsers", "getSurface", "getGlobalSurface",
            "getPrivateSurface", "getSurfaceByName", "getResolution", "waitForResolution", "addText", "clear",
            "getCaptureControl", "addMessage", "getMessages", "clearMessages", "setHudBackground", "setHudVisible" }) {
            assertTrue(
                Arrays.asList(methods)
                    .contains(expected),
                "missing Lua method " + expected);
        }
        for (String forbidden : new String[] { "getHost", "getComputerId", "isSessionActive", "hasComputers",
            "computerCount", "activateNow", "deactivateNow", "clearState", "resetPassiveHud", "setSource", "reset",
            "drainTasksForTest", "markRequestForTest" }) {
            assertFalse(
                Arrays.asList(methods)
                    .contains(forbidden),
                "internal/test seam leaked to the glasses global API: " + forbidden);
        }
    }

    private static String classResourceText(Class<?> type) throws IOException {
        String resource = type.getSimpleName() + ".class";
        InputStream stream = type.getResourceAsStream(resource);
        assertNotNull(stream, "missing class resource " + resource);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.ISO_8859_1);
        } finally {
            stream.close();
        }
    }

    /** Small shared fixture for the segregation test without pulling in the test-only debug host. */
    private static final class GlassesComputerHostTestSupport {

        private static IComputerAccess computer(int computerId) {
            IComputerAccess computer = org.mockito.Mockito.mock(IComputerAccess.class);
            org.mockito.Mockito.when(computer.getID())
                .thenReturn(computerId);
            return computer;
        }

        private static WearerState wearer(int computerId, long terminalId, String name) {
            net.minecraft.entity.player.EntityPlayerMP player = org.mockito.Mockito
                .mock(net.minecraft.entity.player.EntityPlayerMP.class);
            player.inventory = new net.minecraft.entity.player.InventoryPlayer(player);
            player.worldObj = org.mockito.Mockito.mock(net.minecraft.world.World.class);
            org.mockito.Mockito.when(player.getUniqueID())
                .thenReturn(java.util.UUID.randomUUID());
            org.mockito.Mockito.when(player.getCommandSenderName())
                .thenReturn(name);
            net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(new ItemGlasses());
            com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding.bind(stack, computerId);
            com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId.set(stack, terminalId);
            player.inventory.armorInventory[3] = stack;
            return new WearerState(player);
        }

        private static final class WearerState {

            private final net.minecraft.entity.player.EntityPlayerMP player;

            private WearerState(net.minecraft.entity.player.EntityPlayerMP player) {
                this.player = player;
            }

            private java.util.List<net.minecraft.entity.player.EntityPlayerMP> source() {
                return java.util.Collections.singletonList(player);
            }
        }
    }
}
