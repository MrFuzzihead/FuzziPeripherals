package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.lua.LuaException;

/** Pocket Computer host binding, holder lifecycle, copy safety and reattachment. */
class PocketComputerGlassesHostTest {

    @AfterEach
    void reset() {
        AdapterRegistry.clear();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void bindUsesTheWornGlassesAndPreservesTheirTerminal() throws Exception {
        EntityPlayerMP holder = holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(501L);
        ItemStack carried = GlassesBindingServiceTest.glasses(502L);
        holder.inventory.armorInventory[3] = worn;
        holder.inventory.mainInventory[1] = carried;
        putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        assertEquals(501L, host.bind());

        assertTrue(host.hasSeenPocketHolder());
        assertTrue(host.isBound());
        assertEquals(7, ComputerBinding.getComputerId(worn));
        assertEquals(501L, TerminalId.get(worn));
        assertEquals(0, ComputerBinding.getComputerId(carried));
        assertEquals(502L, TerminalId.get(carried));
        assertTrue(host.isSessionActive());
        assertEquals(501L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(501L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertTrue(host.acceptsUser(holder));
    }

    @Test
    void bindFallsBackToCarriedGlassesAndServesOnceTheyAreWorn() throws Exception {
        EntityPlayerMP holder = holder("Alice");
        ItemStack carried = GlassesBindingServiceTest.glasses(601L);
        holder.inventory.mainInventory[5] = carried;
        putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        assertEquals(601L, host.bind());

        assertTrue(host.isBound());
        assertTrue(host.isSessionActive());
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertNull(GlassesHostRegistry.get(601L), "carried glasses alone do not claim the terminal");
        assertFalse(host.acceptsUser(holder));

        holder.inventory.mainInventory[5] = null;
        holder.inventory.armorInventory[3] = carried;
        host.refresh();

        assertEquals(
            1,
            host.getUsers()
                .size());
        assertSame(host, GlassesHostRegistry.get(601L));
        assertTrue(host.acceptsUser(holder));
    }

    @Test
    void unbindClearsTheBindingEndsTheSessionAndKeepsTheTerminal() throws Exception {
        EntityPlayerMP holder = holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(701L);
        holder.inventory.armorInventory[3] = worn;
        putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.bind();
        assertSame(host, GlassesHostRegistry.get(701L));

        assertTrue(host.unbind());

        assertFalse(host.isBound());
        assertEquals(0, ComputerBinding.getComputerId(worn));
        assertEquals(701L, TerminalId.get(worn));
        assertFalse(host.isSessionActive());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertNull(GlassesHostRegistry.get(701L));
        assertFalse(host.unbind());
    }

    @Test
    void droppingThePocketComputerEndsAndClearsTheSessionThenReattachesWhenItReturns() throws Exception {
        EntityPlayerMP holder = holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(801L);
        holder.inventory.armorInventory[3] = worn;
        putPocket(holder, 7, 0);
        GlassesWearers.setSource(() -> Collections.singletonList(holder));

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        host.bind();
        host.getGlobalSurface()
            .addText(1, 1, "keep", null);
        assertEquals(
            1,
            host.getGlobalSurface()
                .getAllIds()
                .size());

        holder.inventory.mainInventory[0] = null;
        host.refresh();

        assertFalse(host.isSessionActive());
        assertEquals(0L, host.getTerminalId());
        assertTrue(
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty());
        assertNull(GlassesHostRegistry.get(801L));
        assertTrue(
            host.getUsers()
                .isEmpty());
        assertFalse(host.acceptsUser(holder));
        assertSame(host, ComputerGlassesHosts.get(7), "the running computer host remains registered");

        putPocket(holder, 7, 0);
        host.refresh();

        assertTrue(host.isSessionActive());
        assertEquals(801L, host.getTerminalId());
        assertSame(host, GlassesHostRegistry.get(801L));
        assertEquals(
            1,
            host.getUsers()
                .size());
        assertTrue(host.acceptsUser(holder));
    }

    @Test
    void ambiguousCopiedPocketHoldersAreRejectedForServingAndBinding() {
        EntityPlayerMP alice = holder("Alice");
        EntityPlayerMP bob = holder("Bob");
        ItemStack aliceGlasses = GlassesBindingServiceTest.glasses(901L);
        ItemStack bobGlasses = GlassesBindingServiceTest.glasses(902L);
        alice.inventory.armorInventory[3] = aliceGlasses;
        bob.inventory.armorInventory[3] = bobGlasses;
        putPocket(alice, 7, 0);
        putPocket(bob, 7, 0);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        assertThrows(LuaException.class, host::bind);
        assertFalse(host.isBound());
        host.refresh();
        assertFalse(host.isSessionActive());
        assertNull(GlassesHostRegistry.get(901L));

        assertTrue(aliceGlasses.getTagCompound() == null || !ComputerBinding.isBound(aliceGlasses));
        assertTrue(bobGlasses.getTagCompound() == null || !ComputerBinding.isBound(bobGlasses));
    }

    @Test
    void aWornGlassesCopyCannotServeBeforeAnyPocketHolderIsResolvedOrStealAnotherTerminal() {
        EntityPlayerMP alice = holder("Alice");
        EntityPlayerMP bob = holder("Bob");
        ItemStack aliceGlasses = GlassesBindingServiceTest.glasses(1001L);
        ItemStack bobGlasses = GlassesBindingServiceTest.glasses(1001L);
        alice.inventory.armorInventory[3] = aliceGlasses;
        bob.inventory.armorInventory[3] = bobGlasses;
        putPocket(alice, 7, 0);
        putPocket(bob, 8, 0);
        ComputerBinding.bind(aliceGlasses, 7);
        ComputerBinding.bind(bobGlasses, 8);
        GlassesWearers.setSource(() -> Arrays.asList(alice, bob));

        PocketComputerGlassesHost first = new PocketComputerGlassesHost(7);
        first.refresh();
        assertSame(first, GlassesHostRegistry.get(1001L));

        PocketComputerGlassesHost second = new PocketComputerGlassesHost(8);
        second.refresh();

        assertFalse(second.isSessionActive(), "the copied terminal is already owned by the first host");
        assertSame(first, GlassesHostRegistry.get(1001L));
        assertFalse(second.acceptsUser(bob));

        PocketComputerGlassesHost noHolder = new PocketComputerGlassesHost(9);
        noHolder.refresh();
        assertFalse(noHolder.isSessionActive());
        assertFalse(noHolder.acceptsUser(alice));
    }

    @Test
    void nonPocketComputersCannotBindAndNeverExposePocketOwnership() {
        EntityPlayerMP alice = holder("Alice");
        ItemStack worn = GlassesBindingServiceTest.glasses(1101L);
        alice.inventory.armorInventory[3] = worn;
        GlassesWearers.setSource(() -> Collections.singletonList(alice));

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(7);
        assertThrows(LuaException.class, host::bind);
        assertThrows(LuaException.class, host::unbind);
        assertFalse(host.isBound());
        host.refresh();
        assertFalse(host.isSessionActive());
        assertFalse(host.hasSeenPocketHolder());
        assertEquals(0, ComputerBinding.getComputerId(worn));
    }

    @Test
    void adapterExposesOnlyThePocketBindingCallsForPocketHosts() {
        AdapterRegistry.register(new GlassesHostAdapter());
        AdapterRegistry.register(new GlassesPocketHostAdapter());
        PocketComputerGlassesHost pocket = new PocketComputerGlassesHost(7);
        ComputerGlassesHost fixed = new ComputerGlassesHost(8);
        TileGlassesDebugHost debug = new TileGlassesDebugHost();

        try {
            String pocketSurface = AdapterRegistry.getAdapterSource(pocket);
            assertNotNull(pocketSurface);
            assertTrue(pocketSurface.contains("fuzziperipherals_glasses_pocket_host"));
            assertTrue(
                Arrays.asList(
                    AdapterRegistry.peripheralFor(pocket, 2)
                        .getMethodNames())
                    .contains("bind"));
            assertTrue(
                Arrays.asList(
                    AdapterRegistry.peripheralFor(pocket, 2)
                        .getMethodNames())
                    .contains("unbind"));
            assertTrue(
                Arrays.asList(
                    AdapterRegistry.peripheralFor(pocket, 2)
                        .getMethodNames())
                    .contains("isBound"));

            for (String method : new String[] { "bind", "unbind", "isBound" }) {
                assertFalse(
                    Arrays.asList(
                        AdapterRegistry.peripheralFor(fixed, 2)
                            .getMethodNames())
                        .contains(method),
                    "fixed Computer hosts must not expose " + method);
                assertFalse(
                    Arrays.asList(
                        AdapterRegistry.peripheralFor(debug, 3)
                            .getMethodNames())
                        .contains(method),
                    "debug hosts must not expose " + method);
            }
        } finally {
            debug.invalidate();
        }
    }

    static EntityPlayerMP holder(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        return player;
    }

    static void putPocket(EntityPlayerMP player, int computerId, int slot) {
        player.inventory.mainInventory[slot] = PocketComputersTest.pocket(computerId);
    }
}
