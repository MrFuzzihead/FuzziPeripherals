package com.mrfuzzihead.fuzziperipherals.content.computercraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.media.IMedia;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.items.IComputerItem;
import dan200.computercraft.shared.media.items.ItemPrintout;
import dan200.computercraft.shared.turtle.items.ITurtleItem;
import dan200.computercraft.shared.util.Colour;

class ComputerCraftMetadataTest {

    @Test
    void readsComputerMetadata() {
        ItemStack stack = new ItemStack(new TestComputerItem());
        Map<Object, Object> details = details(stack);
        Map<?, ?> data = (Map<?, ?>) details.get("computer");
        assertEquals(7, data.get("id"));
        assertEquals("control", data.get("label"));
        assertEquals("Advanced", data.get("type"));
    }

    @Test
    void readsTurtleUpgradesAndFuel() {
        ItemStack stack = new ItemStack(new TestTurtleItem());
        Map<Object, Object> details = details(stack);
        Map<?, ?> data = (Map<?, ?>) details.get("turtle");
        assertEquals(42, data.get("fuel"));
        assertEquals("Sensory", ((Map<?, ?>) data.get("left")).get("adjective"));
    }

    @Test
    void readsDiskMetadata() {
        ItemStack stack = new ItemStack(new TestMediaItem());
        Map<Object, Object> details = details(stack);
        Map<?, ?> data = (Map<?, ?>) details.get("disk");
        assertEquals("disk", data.get("label"));
        assertEquals("record", data.get("record"));
    }

    @Test
    void readsPrintoutMetadata() {
        ItemStack stack = new ItemStack(new ItemPrintout());
        Map<Object, Object> details = details(stack);
        Map<?, ?> data = (Map<?, ?>) details.get("printout");
        assertNotNull(data);
        assertTrue(data.containsKey("pages"));
    }

    private static Map<Object, Object> details(ItemStack stack) {
        Map<Object, Object> details = new LinkedHashMap<>();
        new ComputerItemMetadata().addDetails(stack, details);
        new TurtleItemMetadata().addDetails(stack, details);
        new MediaItemMetadata().addDetails(stack, details);
        new PrintoutItemMetadata().addDetails(stack, details);
        return details;
    }

    private static final class TestComputerItem extends Item implements IComputerItem {

        @Override
        public int getComputerID(ItemStack stack) {
            return 7;
        }

        @Override
        public String getLabel(ItemStack stack) {
            return "control";
        }

        @Override
        public ComputerFamily getFamily(ItemStack stack) {
            return ComputerFamily.Advanced;
        }
    }

    private static final class TestTurtleItem extends Item implements ITurtleItem {

        @Override
        public int getComputerID(ItemStack stack) {
            return 8;
        }

        @Override
        public String getLabel(ItemStack stack) {
            return "turtle";
        }

        @Override
        public ComputerFamily getFamily(ItemStack stack) {
            return ComputerFamily.Normal;
        }

        @Override
        public ITurtleUpgrade getUpgrade(ItemStack stack, TurtleSide side) {
            return side == TurtleSide.Left ? new TestUpgrade() : null;
        }

        @Override
        public int getFuelLevel(ItemStack stack) {
            return 42;
        }

        @Override
        public Colour getColour(ItemStack stack) {
            return null;
        }

        @Override
        public ResourceLocation getOverlay(ItemStack stack) {
            return null;
        }

        @Override
        public ResourceLocation getHatOverlay(ItemStack stack) {
            return null;
        }
    }

    private static final class TestUpgrade implements ITurtleUpgrade {

        @Override
        public int getUpgradeID() {
            return 999;
        }

        @Override
        public String getUnlocalisedAdjective() {
            return "Sensory";
        }

        @Override
        public TurtleUpgradeType getType() {
            return TurtleUpgradeType.Peripheral;
        }

        @Override
        public ItemStack getCraftingItem() {
            return null;
        }

        @Override
        public dan200.computercraft.api.peripheral.IPeripheral createPeripheral(
            dan200.computercraft.api.turtle.ITurtleAccess turtle, TurtleSide side) {
            return null;
        }

        @Override
        public dan200.computercraft.api.turtle.TurtleCommandResult useTool(
            dan200.computercraft.api.turtle.ITurtleAccess turtle, TurtleSide side,
            dan200.computercraft.api.turtle.TurtleVerb verb, int direction) {
            return null;
        }

        @Override
        public IIcon getIcon(dan200.computercraft.api.turtle.ITurtleAccess turtle, TurtleSide side) {
            return null;
        }

        @Override
        public void update(dan200.computercraft.api.turtle.ITurtleAccess turtle, TurtleSide side) {}
    }

    private static final class TestMediaItem extends Item implements IMedia {

        @Override
        public String getLabel(ItemStack stack) {
            return "disk";
        }

        @Override
        public boolean setLabel(ItemStack stack, String label) {
            return false;
        }

        @Override
        public String getAudioTitle(ItemStack stack) {
            return "record";
        }

        @Override
        public String getAudioRecordName(ItemStack stack) {
            return "record";
        }

        @Override
        public IMount createDataMount(ItemStack stack, World world) {
            return null;
        }
    }
}
