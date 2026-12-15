package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/**
 * W5c regression guards: Turtle support stays on the shared fixed-Computer path with no Backhand or Turtle-specific
 * host, and W5b Pocket binding through the shared binding service remains unaffected.
 */
class GlassesTurtleRegressionTest {

    @AfterEach
    void cleanup() {
        AdapterRegistry.clear();
        GlassesWearers.reset();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesResolutionCache.clearAll();
        GlassesServerEvents.reset();
    }

    @Test
    void turtleSupportAddsNoBackhandOrTurtleSpecificHostDependencyInBytecode() throws Exception {
        for (Class<?> type : new Class<?>[] { ItemGlasses.class, ComputerGlassesHost.class, ComputerGlassesHosts.class,
            ComputerIds.class, GlassesComputerApi.class, GlassesComputerApiFactory.class, GlassesHostAdapter.class }) {
            String bytecode = classResourceText(type).toLowerCase(Locale.ROOT);
            assertFalse(bytecode.contains("backhand"), type.getSimpleName() + " must not depend on Backhand");
            assertFalse(
                bytecode.contains("org/junit") || bytecode.contains("org/mockito") || bytecode.contains("gametest"),
                type.getSimpleName() + " must not reference test classes");
        }
        for (Class<?> type : new Class<?>[] { ComputerGlassesHost.class, ComputerGlassesHosts.class, ComputerIds.class,
            GlassesComputerApi.class, GlassesComputerApiFactory.class, GlassesHostAdapter.class }) {
            String bytecode = classResourceText(type);
            assertFalse(
                bytecode.contains("TileTurtle") || bytecode.contains("ItemTurtleBase"),
                type.getSimpleName() + " must reuse the fixed-Computer path without Turtle-specific branching");
        }
        String itemGlasses = classResourceText(ItemGlasses.class);
        assertFalse(
            itemGlasses.contains("ItemTurtleBase"),
            "Turtle binding must not introduce a Turtle-specific glasses item path");
    }

    @Test
    void turtleBindingIsIndependentOfAPocketBindingOnAnotherStack() {
        EntityPlayerMP pocketHolder = player("PocketHolder");
        ItemStack pocketGlasses = new ItemStack(new ItemGlasses());
        pocketHolder.inventory.armorInventory[3] = pocketGlasses;
        GlassesBindingService.BindResult pocketResult = GlassesBindingService.bind(pocketHolder, 7);
        assertNotNull(pocketResult);
        long pocketTerminal = TerminalId.get(pocketGlasses);
        assertTrue(pocketTerminal > 0L);

        EntityPlayerMP turtleWearer = player("TurtleWearer");
        ItemStack turtleGlasses = new ItemStack(new ItemGlasses());
        turtleWearer.inventory.armorInventory[3] = turtleGlasses;
        World world = mock(World.class);
        TileTurtle turtle = mock(TileTurtle.class);
        ServerComputer computer = mock(ServerComputer.class);
        when(computer.getID()).thenReturn(32);
        when(turtle.getWorldObj()).thenReturn(world);
        when(turtle.getServerComputer()).thenReturn(computer);
        when(world.getTileEntity(0, 0, 0)).thenReturn(turtle);
        EntityPlayer clicker = mock(EntityPlayer.class);
        assertTrue(
            ((ItemGlasses) turtleGlasses.getItem())
                .onItemUse(turtleGlasses, clicker, world, 0, 0, 0, 1, 0.5F, 0.5F, 0.5F));
        long turtleTerminal = TerminalId.get(turtleGlasses);
        assertTrue(turtleTerminal > 0L);
        assertTrue(turtleTerminal != pocketTerminal);

        assertEquals(7, ComputerBinding.getComputerId(pocketGlasses));
        assertEquals(pocketTerminal, TerminalId.get(pocketGlasses));
        assertEquals(32, ComputerBinding.getComputerId(turtleGlasses));
        assertTrue(GlassesBindingService.isBound(pocketHolder, 7));
        assertFalse(GlassesBindingService.isBound(pocketHolder, 32));
        assertFalse(GlassesBindingService.isBound(turtleWearer, 7));

        GlassesWearers.setSource(() -> Arrays.asList(pocketHolder, turtleWearer));
        ComputerGlassesHost turtleHost = new ComputerGlassesHost(32);
        turtleHost.activate();
        GlassesServerEvents.drainTasksForTest();

        assertSame(turtleHost, ComputerGlassesHosts.get(32));
        assertSame(turtleHost, GlassesHostRegistry.get(turtleTerminal));
        assertTrue(turtleHost.acceptsUser(turtleWearer));
        assertFalse(turtleHost.acceptsUser(pocketHolder));
        assertEquals(Collections.singletonList(turtleWearer), turtleHost.getUsers());
        assertTrue(GlassesBindingService.isBound(pocketHolder, 7));
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        player.inventory = new InventoryPlayer(player);
        player.worldObj = mock(World.class);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        when(player.getCommandSenderName()).thenReturn(name);
        return player;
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
}
