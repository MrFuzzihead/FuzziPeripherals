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
        assertEquals("\u00a7eUnclaimed - wear to bind", unclaimed.get(1));

        UUID owner = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        NeuralNbt.setOwner(stack, owner);
        NeuralNbt.setComputerId(stack, 7);
        List<String> bound = new ArrayList<>();
        item.addInformation(stack, null, bound, false);
        assertEquals(3, bound.size());
        assertEquals(tooltipKey, bound.get(0));
        assertEquals("\u00a7aBound to " + owner, bound.get(1));
        assertEquals("\u00a7bComputer: 7", bound.get(2));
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
