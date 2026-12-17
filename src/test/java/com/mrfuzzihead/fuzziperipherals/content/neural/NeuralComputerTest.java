package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.Test;

class NeuralComputerTest {

    private static final UUID HOST = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OWNER = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void constructorExposesIdentityAndAdvancedTerminalContract() {
        NeuralComputer computer = new NeuralComputer(world(), 42, "lab", 7, HOST, OWNER);

        assertEquals(42, computer.getID());
        assertEquals(7, computer.getInstanceID());
        assertEquals("lab", computer.getLabel());
        assertEquals(HOST, computer.getHostUuid());
        assertEquals(OWNER, computer.getOwnerUuid());
        assertEquals(HOST.toString(), computer.getHostId());
        assertTrue(computer.matchesIdentity(HOST, OWNER, 42));
        assertFalse(computer.matchesIdentity(HOST, UUID.randomUUID(), 42));
        assertFalse(computer.matchesIdentity(HOST, OWNER, 43));
    }

    @Test
    void constructorRejectsInvalidIdentityAndIds() {
        assertThrows(IllegalArgumentException.class, () -> new NeuralComputer(world(), 0, "bad", 0, HOST, OWNER));
        assertThrows(IllegalArgumentException.class, () -> new NeuralComputer(world(), 1, "bad", -1, HOST, OWNER));
        assertThrows(IllegalArgumentException.class, () -> new NeuralComputer(world(), 1, "bad", 0, null, OWNER));
        assertThrows(IllegalArgumentException.class, () -> new NeuralComputer(world(), 1, "bad", 0, HOST, null));
    }

    @Test
    void ownerCheckUsesTheStableOwnerUuid() {
        NeuralComputer computer = new NeuralComputer(world(), 42, "lab", 7, HOST, OWNER);
        EntityPlayer owner = mock(EntityPlayer.class);
        EntityPlayer stranger = mock(EntityPlayer.class);
        when(owner.getUniqueID()).thenReturn(OWNER);
        when(stranger.getUniqueID()).thenReturn(UUID.randomUUID());

        assertTrue(computer.isOwner(owner));
        assertFalse(computer.isOwner(stranger));
        assertFalse(computer.isOwner(null));
    }

    private static World world() {
        World world = mock(World.class);
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = 0;
        try {
            Field field = World.class.getDeclaredField("provider");
            field.setAccessible(true);
            field.set(world, provider);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not set test world provider", e);
        }
        return world;
    }
}
