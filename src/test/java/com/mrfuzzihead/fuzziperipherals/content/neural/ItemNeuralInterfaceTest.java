package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

class ItemNeuralInterfaceTest {

    @AfterEach
    void resetSlots() {
        NeuralSlots.resetForTest();
    }

    @Test
    void itemMetadataAndCreativeTab() {
        ItemNeuralInterface item = new ItemNeuralInterface();
        ItemStack stack = new ItemStack(item);

        assertEquals(1, item.getItemStackLimit());
        assertEquals(ContentRegistry.CREATIVE_TAB, item.getCreativeTab());
        assertNull(stack.getTagCompound());
        assertEquals("item.fuzziperipherals.neural_interface", item.getUnlocalizedName());
    }

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void tooltipStatesCoverNoSlotUnclaimedAndOwnerBound() {
        ItemNeuralInterface item = new ItemNeuralInterface();
        ItemStack stack = new ItemStack(item);
        String tooltipKey = StatCollector.translateToLocal("item.fuzziperipherals.neural_interface.tooltip");

        List<String> noSlot = new ArrayList<>();
        item.addInformation(stack, null, noSlot, false);
        assertEquals(2, noSlot.size());
        assertEquals(tooltipKey, noSlot.get(0));
        assertEquals("\u00a7cRequires a Baubles brain or head slot", noSlot.get(1));

        NeuralSlots.setActive(slot(stack, "brain"));
        List<String> unclaimed = new ArrayList<>();
        item.addInformation(stack, null, unclaimed, false);
        assertEquals(2, unclaimed.size());
        assertEquals(tooltipKey, unclaimed.get(0));
        assertEquals("\u00a7eUnclaimed - wear or right-click to claim", unclaimed.get(1));

        UUID owner = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        NeuralNbt.setOwner(stack, owner);
        NeuralNbt.setComputerId(stack, 7);
        List<String> boundFallback = new ArrayList<>();
        item.addInformation(stack, null, boundFallback, false);
        assertEquals(3, boundFallback.size());
        assertEquals(tooltipKey, boundFallback.get(0));
        assertEquals("\u00a7aBound to " + owner, boundFallback.get(1));
        assertEquals("\u00a7bComputer: 7", boundFallback.get(2));

        NeuralNbt.setOwnerName(stack, "Alice");
        NeuralNbt.setLabel(stack, "BrainLab");
        List<String> boundNamed = new ArrayList<>();
        item.addInformation(stack, null, boundNamed, false);
        assertEquals(3, boundNamed.size());
        assertEquals(tooltipKey, boundNamed.get(0));
        assertEquals("\u00a7aBound to Alice", boundNamed.get(1));
        assertEquals("\u00a7bComputer: BrainLab", boundNamed.get(2));
    }

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void tooltipResolvesOwnerNameFromWearingPlayerAndComputerIdFallback() {
        ItemNeuralInterface item = new ItemNeuralInterface();
        ItemStack stack = new ItemStack(item);
        NeuralSlots.setActive(slot(stack, "brain"));
        UUID owner = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        NeuralNbt.setOwner(stack, owner);
        NeuralNbt.setComputerId(stack, 42);
        EntityPlayer player = org.mockito.Mockito.mock(EntityPlayer.class);
        org.mockito.Mockito.when(player.getUniqueID())
            .thenReturn(owner);
        org.mockito.Mockito.when(player.getCommandSenderName())
            .thenReturn("DevName");

        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, player, tooltip, false);
        assertEquals("\u00a7aBound to DevName", tooltip.get(1));
        assertEquals("\u00a7bComputer: 42", tooltip.get(2));
    }

    @Test
    void freshStackHasNoIdentityOrComputerId() {
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        assertNull(NeuralNbt.getRoot(stack));
        assertFalse(NeuralNbt.hasComputerId(stack));
        assertFalse(NeuralNbt.hasInstanceId(stack));
        assertFalse(NeuralNbt.hasSessionId(stack));
        assertNull(NeuralNbt.getHostId(stack));
        assertNull(NeuralNbt.getOwner(stack));
    }

    @Test
    void plethoraTexturesAreBundled() throws Exception {
        try (
            InputStream item = ItemNeuralInterfaceTest.class
                .getResourceAsStream("/assets/fuzziperipherals/textures/items/neural_interface.png");
            InputStream model = ItemNeuralInterfaceTest.class
                .getResourceAsStream("/assets/fuzziperipherals/textures/models/neural_interface.png")) {
            assertNotNull(item, "neural interface item texture must be bundled");
            assertNotNull(model, "neural interface model texture must be bundled");
            assertTrue(item.read() >= 0);
            assertTrue(model.read() >= 0);
        }
    }

    private static NeuralSlot slot(ItemStack stack, String name) {
        return new NeuralSlot() {

            @Override
            public ItemStack get(EntityPlayer player) {
                return stack;
            }

            @Override
            public void set(EntityPlayer player, ItemStack value) {}

            @Override
            public String getName() {
                return name;
            }

            @Override
            public boolean isAvailable() {
                return true;
            }
        };
    }
}
