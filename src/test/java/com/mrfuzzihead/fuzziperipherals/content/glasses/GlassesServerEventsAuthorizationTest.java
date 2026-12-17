package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.api.peripheral.IComputerAccess;

/** Server-tick authorization and host-rebinding behavior for computer-bound glasses hosts. */
class GlassesServerEventsAuthorizationTest {

    private static final Field SERVER_FIELD = mcServerField();
    private static final long TERMINAL_ID = 99L;

    private Object originalServer;

    @BeforeEach
    void captureServer() throws Exception {
        originalServer = SERVER_FIELD.get(null);
    }

    @AfterEach
    void cleanup() throws Exception {
        SERVER_FIELD.set(null, originalServer);
        GlassesServerEvents.reset();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void copiedGlassesBoundToAnotherComputerDoNotReceiveTheOriginalHostsEvents() throws Exception {
        EntityPlayerMP alice = player("Alice", 7, TERMINAL_ID);
        EntityPlayerMP bob = player("Bob", 8, TERMINAL_ID);
        GlassesWearers.setSource(() -> java.util.Arrays.asList(alice, bob));
        ComputerGlassesHost hostA = new ComputerGlassesHost(7);
        ComputerGlassesHost hostB = new ComputerGlassesHost(8);
        hostA.refresh();
        hostB.refresh();
        assertSame(hostA, GlassesHostRegistry.get(TERMINAL_ID));
        assertNotSame(hostB, GlassesHostRegistry.get(TERMINAL_ID));
        UUID aliceId = alice.getUniqueID();
        UUID bobId = bob.getUniqueID();
        IComputerAccess computerA = mock(IComputerAccess.class);
        hostA.addComputer(computerA);
        clearInvocations(computerA);
        installServer(alice, bob);

        GlassesServerEvents.tick();

        verify(computerA).queueEvent(
            eq("glasses_attach"),
            aryEq(new Object[] { TerminalId.format(TERMINAL_ID), "Alice", aliceId.toString() }));
        verify(computerA, never()).queueEvent(
            eq("glasses_attach"),
            aryEq(new Object[] { TerminalId.format(TERMINAL_ID), "Bob", bobId.toString() }));
        assertEquals(
            1,
            hostA.getUsers()
                .size());
        assertSame(
            alice,
            hostA.getUsers()
                .get(0));
    }

    @Test
    void rebindingBetweenComputersDetachesTheOldHostThenAttachesTheNewHost() throws Exception {
        EntityPlayerMP alice = player("Alice", 7, TERMINAL_ID);
        GlassesWearers.setSource(() -> Collections.singletonList(alice));
        ComputerGlassesHost hostA = new ComputerGlassesHost(7);
        ComputerGlassesHost hostB = new ComputerGlassesHost(8);
        hostA.refresh();
        UUID aliceId = alice.getUniqueID();
        IComputerAccess computerA = mock(IComputerAccess.class);
        IComputerAccess computerB = mock(IComputerAccess.class);
        hostA.addComputer(computerA);
        hostB.addComputer(computerB);
        clearInvocations(computerA, computerB);
        installServer(alice);

        GlassesServerEvents.tick();
        verify(computerA).queueEvent(
            eq("glasses_attach"),
            aryEq(new Object[] { TerminalId.format(TERMINAL_ID), "Alice", aliceId.toString() }));
        clearInvocations(computerA, computerB);

        ItemStack worn = GlassesSlots.worn(alice);
        GlassesResolutionCache.accept(
            alice,
            new com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage(
                TERMINAL_ID,
                0,
                427,
                240));
        ComputerBinding.bind(worn, 8);
        assertEquals(TERMINAL_ID, TerminalId.get(worn), "rebinding keeps the same terminal id");
        hostA.requestRefresh();
        hostB.activate();

        GlassesServerEvents.tick();
        verify(computerA).queueEvent(
            eq("glasses_detach"),
            aryEq(new Object[] { TerminalId.format(TERMINAL_ID), "Alice", aliceId.toString() }));
        verify(computerA, never()).queueEvent(
            eq("glasses_attach"),
            aryEq(new Object[] { TerminalId.format(TERMINAL_ID), "Alice", aliceId.toString() }));
        assertSame(hostB, GlassesHostRegistry.get(TERMINAL_ID));
        assertNull(GlassesResolutionCache.get(alice, TERMINAL_ID));

        GlassesServerEvents.tick();
        verify(computerB).queueEvent(
            eq("glasses_attach"),
            aryEq(new Object[] { TerminalId.format(TERMINAL_ID), "Alice", aliceId.toString() }));
    }

    private static EntityPlayerMP player(String name, int computerId, long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn(name);
        ItemStack stack = new ItemStack(new ItemGlasses());
        ComputerBinding.bind(stack, computerId);
        TerminalId.set(stack, terminalId);
        player.inventory.armorInventory[3] = stack;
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
}
