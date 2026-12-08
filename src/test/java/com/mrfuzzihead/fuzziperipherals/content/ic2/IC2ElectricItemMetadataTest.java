package com.mrfuzzihead.fuzziperipherals.content.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import ic2.api.item.IElectricItem;

class IC2ElectricItemMetadataTest {

    private static final class TestElectricItem extends Item implements IElectricItem {

        @Override
        public boolean canProvideEnergy(ItemStack stack) {
            return true;
        }

        @Override
        public Item getChargedItem(ItemStack stack) {
            return this;
        }

        @Override
        public Item getEmptyItem(ItemStack stack) {
            return this;
        }

        @Override
        public double getMaxCharge(ItemStack stack) {
            return 10000.0D;
        }

        @Override
        public int getTier(ItemStack stack) {
            return 2;
        }

        @Override
        public double getTransferLimit(ItemStack stack) {
            return 128.0D;
        }
    }

    @Test
    void electricItemDetailsAreAdded() {
        Map<Object, Object> details = new LinkedHashMap<>();
        new IC2ElectricItemMetadata().addDetails(new ItemStack(new TestElectricItem()), details);

        @SuppressWarnings("unchecked")
        Map<Object, Object> electric = (Map<Object, Object>) details.get("electric");
        assertEquals(2, electric.get("tier"));
        assertEquals(10000.0D, electric.get("maxCharge"));
        assertEquals(128.0D, electric.get("transferLimit"));
        assertEquals(Boolean.TRUE, electric.get("canProvideEnergy"));
    }

    @Test
    void normalItemsAreLeftAlone() {
        Map<Object, Object> details = new LinkedHashMap<>();
        new IC2ElectricItemMetadata().addDetails(new ItemStack(new Item()), details);

        assertFalse(details.containsKey("electric"));
    }
}
