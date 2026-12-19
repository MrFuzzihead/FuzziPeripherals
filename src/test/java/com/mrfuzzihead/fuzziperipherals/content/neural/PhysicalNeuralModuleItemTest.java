package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

class PhysicalNeuralModuleItemTest {

    @Test
    void explicitStableItemToModuleIdMappingIsValidated() {
        ItemNeuralModule kinetic = new ItemNeuralModule(
            NeuralModuleItems.KINETIC_MODULE_ID,
            NeuralModuleItems.KINETIC_ITEM_NAME);
        ItemNeuralModule bay = new ItemNeuralModule(
            NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
            NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME);
        assertEquals(NeuralModuleItems.KINETIC_MODULE_ID, kinetic.getModuleId());
        assertEquals(NeuralModuleItems.KINETIC_ITEM_NAME, kinetic.getRegistryItemName());
        assertEquals(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID, bay.getModuleId());
        assertEquals(NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME, bay.getRegistryItemName());
        assertEquals("kinetic_augment", NeuralModuleItems.expectedItemName(NeuralModuleItems.KINETIC_MODULE_ID));
        assertEquals("peripheral_bay", NeuralModuleItems.expectedItemName(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID));

        assertTrue(NeuralModuleItems.isKnownMapping(NeuralModuleItems.KINETIC_MODULE_ID, "kinetic_augment"));
        assertFalse(NeuralModuleItems.isKnownMapping(NeuralModuleItems.KINETIC_MODULE_ID, "peripheral_bay"));
        assertFalse(NeuralModuleItems.isKnownMapping("fuzziperipherals:unknown", "unknown"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new ItemNeuralModule(NeuralModuleItems.KINETIC_MODULE_ID, "peripheral_bay"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new ItemNeuralModule(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID, "kinetic_augment"));
        assertThrows(IllegalArgumentException.class, () -> new ItemNeuralModule("bad id", "kinetic_augment"));
    }

    @Test
    void physicalModuleItemsHaveMetadataCreativeTabTooltipsAndBundledTexture() throws Exception {
        ItemNeuralModule item = new ItemNeuralModule(
            NeuralModuleItems.KINETIC_MODULE_ID,
            NeuralModuleItems.KINETIC_ITEM_NAME);
        ItemStack stack = new ItemStack(item);
        assertEquals(1, item.getItemStackLimit());
        assertEquals(ContentRegistry.CREATIVE_TAB, item.getCreativeTab());
        assertEquals("item.fuzziperipherals.kinetic_augment", item.getUnlocalizedName());
        assertNull(stack.getTagCompound());
        assertEquals(NeuralModuleItems.KINETIC_MODULE_ID, NeuralModuleItems.moduleId(stack));
        assertTrue(NeuralModuleItems.matchesModule(stack, NeuralModuleItems.KINETIC_MODULE_ID));
        assertFalse(NeuralModuleItems.matchesModule(stack, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID));
        assertTrue(NeuralModuleItems.isModuleItem(stack));

        ItemStack oversized = stack.copy();
        oversized.stackSize = 2;
        assertFalse(NeuralModuleItems.matchesModule(oversized, NeuralModuleItems.KINETIC_MODULE_ID));
        assertFalse(NeuralModuleItems.isModuleItem(oversized));

        @SuppressWarnings({ "unchecked", "rawtypes" })
        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, null, tooltip, false);
        assertEquals(1, tooltip.size());
        assertNotNull(tooltip.get(0));
        assertFalse(
            tooltip.get(0)
                .trim()
                .isEmpty());

        try (
            InputStream kineticTexture = PhysicalNeuralModuleItemTest.class
                .getResourceAsStream("/assets/fuzziperipherals/textures/items/kinetic_augment.png");
            InputStream bayTexture = PhysicalNeuralModuleItemTest.class
                .getResourceAsStream("/assets/fuzziperipherals/textures/items/peripheral_bay.png")) {
            assertNotNull(kineticTexture, "kinetic augment item texture must be bundled");
            assertNotNull(bayTexture, "peripheral bay item texture must be bundled");
            assertTrue(kineticTexture.read() >= 0);
            assertTrue(bayTexture.read() >= 0);
        }
        assertTrue(
            TestNeuralModuleItems.peripheralBayStack()
                .getItem() instanceof ItemNeuralModule);
        assertTrue(
            TestNeuralModuleItems.kineticStack()
                .getItem() instanceof ItemNeuralModule);
        assertEquals(
            NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
            NeuralModuleItems.moduleId(TestNeuralModuleItems.peripheralBayStack()));
    }
}
