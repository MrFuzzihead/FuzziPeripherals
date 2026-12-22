package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class NeuralNbtTest {

    private static final UUID HOST = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID OWNER = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

    @Test
    void absentDataReturnsSafeDefaults() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());

        assertNull(NeuralNbt.getRoot(stack));
        assertNull(NeuralNbt.getHostId(stack));
        assertNull(NeuralNbt.getOwner(stack));
        assertFalse(NeuralNbt.hasComputerId(stack));
        assertEquals(-1, NeuralNbt.getComputerId(stack));
        assertFalse(NeuralNbt.hasInstanceId(stack));
        assertEquals(-1, NeuralNbt.getInstanceId(stack));
        assertFalse(NeuralNbt.hasSessionId(stack));
        assertEquals(0, NeuralNbt.getSessionId(stack));
        assertNull(NeuralNbt.getLabel(stack));
        assertNull(NeuralNbt.getModules(stack));
    }

    @Test
    void identityFieldsRoundTripIndependently() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());

        NeuralNbt.setHostId(stack, HOST);
        assertEquals(HOST, NeuralNbt.getHostId(stack));
        assertNull(NeuralNbt.getOwner(stack));

        NeuralNbt.setOwner(stack, OWNER);
        assertEquals(OWNER, NeuralNbt.getOwner(stack));
        assertEquals(HOST, NeuralNbt.getHostId(stack));
        NeuralNbt.setOwnerName(stack, "  Alice  ");
        assertEquals("Alice", NeuralNbt.getOwnerName(stack));

        NeuralNbt.setComputerId(stack, 42);
        assertTrue(NeuralNbt.hasComputerId(stack));
        assertEquals(42, NeuralNbt.getComputerId(stack));

        NeuralNbt.setInstanceId(stack, 0);
        assertTrue(NeuralNbt.hasInstanceId(stack));
        assertEquals(0, NeuralNbt.getInstanceId(stack));

        NeuralNbt.setSessionId(stack, -123456);
        assertTrue(NeuralNbt.hasSessionId(stack));
        assertEquals(-123456, NeuralNbt.getSessionId(stack));

        NeuralNbt.setLabel(stack, "  Home Brain  ");
        assertEquals("Home Brain", NeuralNbt.getLabel(stack));
    }

    @Test
    void invalidOrPartialTagsAreSanitized() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NBTTagCompound outer = new NBTTagCompound();
        NBTTagCompound root = new NBTTagCompound();
        root.setString(NeuralNbt.HOST_ID_TAG, "not-a-uuid");
        root.setString(NeuralNbt.OWNER_TAG, "also-bad");
        root.setInteger(NeuralNbt.COMPUTER_ID_TAG, -3);
        root.setInteger(NeuralNbt.INSTANCE_ID_TAG, -7);
        root.setString(NeuralNbt.LABEL_TAG, "\u0001\u0002");
        root.setString(NeuralNbt.MODULES_TAG, "wrong-type");
        outer.setTag(NeuralNbt.ROOT_TAG, root);
        stack.setTagCompound(outer);

        assertNull(NeuralNbt.getHostId(stack));
        assertNull(NeuralNbt.getOwner(stack));
        assertNull(NeuralNbt.getOwnerName(stack));
        assertEquals(-1, NeuralNbt.getComputerId(stack));
        assertFalse(NeuralNbt.hasComputerId(stack));
        assertEquals(-1, NeuralNbt.getInstanceId(stack));
        assertFalse(NeuralNbt.hasInstanceId(stack));
        assertFalse(NeuralNbt.hasSessionId(stack));
        assertNull(NeuralNbt.getLabel(stack));
        assertNull(NeuralNbt.getModules(stack));

        NeuralNbt.setComputerId(stack, 0);
        assertFalse(NeuralNbt.hasComputerId(stack));
        NeuralNbt.setLabel(stack, "\t\n");
        assertNull(NeuralNbt.getLabel(stack));
    }

    @Test
    void labelIsControlFreeAndBounded() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NeuralNbt.setLabel(stack, "  a\u0000b\tc  ");
        assertEquals("abc", NeuralNbt.getLabel(stack));

        StringBuilder longLabel = new StringBuilder();
        for (int i = 0; i < NeuralNbt.MAX_LABEL_LENGTH + 10; i++) {
            longLabel.append((char) ('a' + i % 26));
        }
        NeuralNbt.setLabel(stack, longLabel.toString());
        assertEquals(
            NeuralNbt.MAX_LABEL_LENGTH,
            NeuralNbt.getLabel(stack)
                .length());
    }

    @Test
    void modulesAreDefensivelyCopiedAndClearable() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NBTTagCompound modules = new NBTTagCompound();
        modules.setString("neural_control", "enabled");
        NeuralNbt.setModules(stack, modules);
        modules.setString("neural_control", "mutated");

        NBTTagCompound first = NeuralNbt.getModules(stack);
        assertNotNull(first);
        assertEquals("enabled", first.getString("neural_control"));
        first.setString("neural_control", "mutated-again");
        assertEquals(
            "enabled",
            NeuralNbt.getModules(stack)
                .getString("neural_control"));

        NeuralNbt.setModules(stack, null);
        assertNull(NeuralNbt.getModules(stack));
    }

    @Test
    void clearRuntimeIdsPreservesPersistentIdentityAndClearRemovesRoot() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        NeuralNbt.setHostId(stack, HOST);
        NeuralNbt.setOwner(stack, OWNER);
        NeuralNbt.setOwnerName(stack, "Alice");
        NeuralNbt.setComputerId(stack, 9);
        NeuralNbt.setInstanceId(stack, 4);
        NeuralNbt.setSessionId(stack, 77);
        NeuralNbt.setLabel(stack, "brain");
        stack.getTagCompound()
            .setString("other", "keep");

        NeuralNbt.clearRuntimeIds(stack);
        assertEquals(HOST, NeuralNbt.getHostId(stack));
        assertEquals(OWNER, NeuralNbt.getOwner(stack));
        assertEquals("Alice", NeuralNbt.getOwnerName(stack));
        assertEquals(9, NeuralNbt.getComputerId(stack));
        assertEquals("brain", NeuralNbt.getLabel(stack));
        assertFalse(NeuralNbt.hasInstanceId(stack));
        assertFalse(NeuralNbt.hasSessionId(stack));
        assertEquals(
            "keep",
            stack.getTagCompound()
                .getString("other"));

        NeuralNbt.clear(stack);
        assertNull(NeuralNbt.getRoot(stack));
        assertEquals(
            "keep",
            stack.getTagCompound()
                .getString("other"));
    }

    @Test
    void nullStacksAreTolerated() {
        assertNull(NeuralNbt.getRoot(null));
        assertNull(NeuralNbt.getHostId(null));
        assertNull(NeuralNbt.getOwnerName(null));
        assertEquals(-1, NeuralNbt.getComputerId(null));
        assertEquals(-1, NeuralNbt.getInstanceId(null));
        assertNull(NeuralNbt.getLabel(null));
        NeuralNbt.setLabel(null, "ignored");
        NeuralNbt.setOwnerName(null, "ignored");
        NeuralNbt.setComputerId(null, 3);
        NeuralNbt.clearRuntimeIds(null);
        NeuralNbt.clear(null);
    }
}
