package com.mrfuzzihead.fuzziperipherals.content.mfr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import powercrystals.minefactoryreloaded.api.IDeepStorageUnit;
import powercrystals.minefactoryreloaded.item.ItemSafariNet;

class MfrMetadataTest {

    @Test
    void readsDeepStorageWithoutLoadingMachineTiles() {
        IDeepStorageUnit storage = mock(IDeepStorageUnit.class);
        when(storage.getStoredItemType()).thenReturn(new ItemStack(new Item()));
        when(storage.getMaxStoredCount()).thenReturn(4096);
        MfrDeepStorageAdapter adapter = new MfrDeepStorageAdapter();
        assertNotNull(adapter.getStoredItems(storage));
        assertEquals(4096, adapter.getMaxStoredItems(storage));
    }

    @Test
    void readsSafariNetMetadata() {
        ItemStack stack = new ItemStack(new ItemSafariNet(0));
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", "Pig");
        stack.setTagCompound(tag);
        Map<Object, Object> details = new LinkedHashMap<>();
        new MfrSafariNetMetadata().addDetails(stack, details);
        assertNotNull(details.get("safari_net"));
        assertTrue(details.get("safari_net") instanceof Map);
        @SuppressWarnings("unchecked")
        Map<Object, Object> safari = (Map<Object, Object>) details.get("safari_net");
        assertEquals("Pig", safari.get("captured"));
    }
}
