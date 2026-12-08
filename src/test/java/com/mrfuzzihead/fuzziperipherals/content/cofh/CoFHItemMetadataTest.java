package com.mrfuzzihead.fuzziperipherals.content.cofh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import cofh.api.energy.IEnergyContainerItem;
import cofh.api.item.IAugmentItem;
import cofh.api.item.IEmpowerableItem;
import cofh.api.item.IInventoryContainerItem;
import cofh.api.item.IMultiModeItem;

class CoFHItemMetadataTest {

    private static final class TestCoFHItem extends Item
        implements IEnergyContainerItem, IAugmentItem, IEmpowerableItem, IInventoryContainerItem, IMultiModeItem {

        @Override
        public int receiveEnergy(ItemStack stack, int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(ItemStack stack, int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored(ItemStack stack) {
            return 100;
        }

        @Override
        public int getMaxEnergyStored(ItemStack stack) {
            return 1000;
        }

        @Override
        public int getAugmentLevel(ItemStack stack, String type) {
            return "speed".equals(type) ? 2 : 0;
        }

        @Override
        public java.util.Set<String> getAugmentTypes(ItemStack stack) {
            return Collections.singleton("speed");
        }

        @Override
        public boolean isEmpowered(ItemStack stack) {
            return true;
        }

        @Override
        public boolean setEmpoweredState(ItemStack stack, boolean state) {
            return state;
        }

        @Override
        public void onStateChange(net.minecraft.entity.player.EntityPlayer player, ItemStack stack) {}

        @Override
        public int getSizeInventory(ItemStack stack) {
            return 9;
        }

        @Override
        public int getMode(ItemStack stack) {
            return 2;
        }

        @Override
        public boolean setMode(ItemStack stack, int mode) {
            return true;
        }

        @Override
        public boolean incrMode(ItemStack stack) {
            return true;
        }

        @Override
        public boolean decrMode(ItemStack stack) {
            return true;
        }

        @Override
        public int getNumModes(ItemStack stack) {
            return 4;
        }

        @Override
        public void onModeChange(net.minecraft.entity.player.EntityPlayer player, ItemStack stack) {}
    }

    @Test
    void cofhItemMetadataIncludesLegacyAndNewKeys() {
        ItemStack stack = new ItemStack(new TestCoFHItem());
        Map<Object, Object> details = new LinkedHashMap<>();
        new CoFHItemMetadata().addDetails(stack, details);

        @SuppressWarnings("unchecked")
        Map<Object, Object> energy = (Map<Object, Object>) details.get("energy_te");
        assertEquals(100, energy.get("energyStored"));
        assertEquals(1000, energy.get("maxEnergyStored"));
        assertTrue(details.get("augumented") instanceof Map);
        assertTrue(details.get("augmented") instanceof Map);
        assertEquals(Boolean.TRUE, details.get("empowered"));
        assertEquals(9, ((Map<?, ?>) details.get("container")).get("size"));
        assertEquals(2, ((Map<?, ?>) details.get("multi_mode")).get("mode"));
        assertEquals(4, ((Map<?, ?>) details.get("multi_mode")).get("modes"));
    }
}
