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

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

class PhysicalNeuralModuleItemTest {

    @Test
    void explicitStableItemToModuleIdMappingIsValidated() {
        ItemNeuralModule kinetic = new ItemNeuralModule(
            NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
            NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME);
        ItemNeuralModule bay = new ItemNeuralModule(
            NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
            NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME);
        ItemNeuralModule link = new ItemNeuralModule(
            NeuralModuleItems.NEURAL_LINK_MODULE_ID,
            NeuralModuleItems.NEURAL_LINK_ITEM_NAME);
        assertEquals(NeuralModuleItems.NEURAL_CONTROL_MODULE_ID, kinetic.getModuleId());
        assertEquals(NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME, kinetic.getRegistryItemName());
        assertEquals(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID, bay.getModuleId());
        assertEquals(NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME, bay.getRegistryItemName());
        assertEquals(NeuralModuleItems.NEURAL_LINK_MODULE_ID, link.getModuleId());
        assertEquals(NeuralModuleItems.NEURAL_LINK_ITEM_NAME, link.getRegistryItemName());
        assertEquals(
            "neural_control_chip",
            NeuralModuleItems.expectedItemName(NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));
        assertEquals("peripheral_bay", NeuralModuleItems.expectedItemName(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID));
        assertEquals("neural_link", NeuralModuleItems.expectedItemName(NeuralModuleItems.NEURAL_LINK_MODULE_ID));

        assertTrue(NeuralModuleItems.isKnownMapping(NeuralModuleItems.NEURAL_CONTROL_MODULE_ID, "neural_control_chip"));
        assertFalse(NeuralModuleItems.isKnownMapping(NeuralModuleItems.NEURAL_CONTROL_MODULE_ID, "peripheral_bay"));
        assertTrue(NeuralModuleItems.isKnownMapping(NeuralModuleItems.NEURAL_LINK_MODULE_ID, "neural_link"));
        assertFalse(NeuralModuleItems.isKnownMapping(NeuralModuleItems.NEURAL_LINK_MODULE_ID, "neural_control_chip"));
        assertFalse(NeuralModuleItems.isKnownMapping("fuzziperipherals:unknown", "unknown"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new ItemNeuralModule(NeuralModuleItems.NEURAL_CONTROL_MODULE_ID, "peripheral_bay"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new ItemNeuralModule(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID, "neural_control_chip"));
        assertThrows(IllegalArgumentException.class, () -> new ItemNeuralModule("bad id", "neural_control_chip"));
    }

    @Test
    void physicalModuleItemsHaveMetadataCreativeTabTooltipsAndBundledTexture() throws Exception {
        ItemNeuralModule item = new ItemNeuralModule(
            NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
            NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME);
        ItemStack stack = new ItemStack(item);
        assertEquals(1, item.getItemStackLimit());
        assertEquals(ContentRegistry.CREATIVE_TAB, item.getCreativeTab());
        assertEquals("item.fuzziperipherals.neural_control_chip", item.getUnlocalizedName());
        assertNull(stack.getTagCompound());
        assertEquals(NeuralModuleItems.NEURAL_CONTROL_MODULE_ID, NeuralModuleItems.moduleId(stack));
        assertTrue(NeuralModuleItems.matchesModule(stack, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));
        assertFalse(NeuralModuleItems.matchesModule(stack, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID));
        assertTrue(NeuralModuleItems.isModuleItem(stack));

        ItemStack oversized = stack.copy();
        oversized.stackSize = 2;
        assertFalse(NeuralModuleItems.matchesModule(oversized, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));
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
            InputStream controlTexture = PhysicalNeuralModuleItemTest.class
                .getResourceAsStream("/assets/fuzziperipherals/textures/items/neural_control_chip.png");
            InputStream bayTexture = PhysicalNeuralModuleItemTest.class
                .getResourceAsStream("/assets/fuzziperipherals/textures/items/peripheral_bay.png")) {
            assertNotNull(controlTexture, "kinetic augment item texture must be bundled");
            assertNotNull(bayTexture, "peripheral bay item texture must be bundled");
            assertTrue(controlTexture.read() >= 0);
            assertTrue(bayTexture.read() >= 0);
        }
        assertTrue(
            TestNeuralModuleItems.peripheralBayStack()
                .getItem() instanceof ItemNeuralModule);
        assertTrue(
            TestNeuralModuleItems.neuralControlStack()
                .getItem() instanceof ItemNeuralModule);
        assertEquals(
            NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
            NeuralModuleItems.moduleId(TestNeuralModuleItems.peripheralBayStack()));

        ItemNeuralModule linkItem = new ItemNeuralModule(
            NeuralModuleItems.NEURAL_LINK_MODULE_ID,
            NeuralModuleItems.NEURAL_LINK_ITEM_NAME);
        ItemStack linkStack = new ItemStack(linkItem);
        assertEquals(1, linkItem.getItemStackLimit());
        assertEquals(ContentRegistry.CREATIVE_TAB, linkItem.getCreativeTab());
        assertEquals("item.fuzziperipherals.neural_link", linkItem.getUnlocalizedName());
        assertNull(linkStack.getTagCompound());
        assertEquals(NeuralModuleItems.NEURAL_LINK_MODULE_ID, NeuralModuleItems.moduleId(linkStack));
        assertTrue(NeuralModuleItems.matchesModule(linkStack, NeuralModuleItems.NEURAL_LINK_MODULE_ID));
        assertFalse(NeuralModuleItems.matchesModule(linkStack, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));
        assertTrue(NeuralModuleItems.isModuleItem(linkStack));

        List<String> linkTooltip = new ArrayList<>();
        linkItem.addInformation(linkStack, null, linkTooltip, false);
        assertEquals(1, linkTooltip.size());
        assertNotNull(linkTooltip.get(0));
        assertFalse(
            linkTooltip.get(0)
                .trim()
                .isEmpty());

        try (InputStream linkTexture = PhysicalNeuralModuleItemTest.class
            .getResourceAsStream("/assets/fuzziperipherals/textures/items/neural_link.png")) {
            assertNotNull(linkTexture, "neural link item texture must be bundled");
            assertTrue(linkTexture.read() >= 0);
        }
        assertTrue(
            TestNeuralModuleItems.neuralLinkStack()
                .getItem() instanceof ItemNeuralModule);
        assertEquals(
            NeuralModuleItems.NEURAL_LINK_MODULE_ID,
            NeuralModuleItems.moduleId(TestNeuralModuleItems.neuralLinkStack()));
    }

    @Test
    void debugConnectorCreativeTabIsOptIn() {
        boolean old = Config.neuralDebugConnectorEnabled;
        try {
            Config.neuralDebugConnectorEnabled = false;
            assertNull(new ItemNeuralDebugConnector().getCreativeTab());
            Config.neuralDebugConnectorEnabled = true;
            assertEquals(ContentRegistry.CREATIVE_TAB, new ItemNeuralDebugConnector().getCreativeTab());
        } finally {
            Config.neuralDebugConnectorEnabled = old;
        }
    }
}
