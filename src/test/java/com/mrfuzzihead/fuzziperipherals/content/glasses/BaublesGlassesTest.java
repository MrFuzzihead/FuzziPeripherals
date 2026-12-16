package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.reflect.Method;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import baubles.api.IBauble;
import baubles.api.expanded.IBaubleExpanded;

class BaublesGlassesTest {

    @Test
    void baublesVariantAdvertisesOnlyTheDedicatedGlassesSlot() {
        ItemBaublesGlasses item = new ItemBaublesGlasses();
        ItemStack stack = new ItemStack(item);
        assertArrayEquals(new String[] { "glasses" }, item.getBaubleTypes(stack));
        assertNull(item.getBaubleType(stack));
        assertTrue(item.canEquip(stack, null));
        assertTrue(item.canUnequip(stack, null));
        item.onEquipped(stack, null);
        item.onWornTick(stack, null);
        item.onUnequipped(stack, null);
    }

    @Test
    void baublesVariantIsBothAGlassesItemAndAnExpandedBauble() {
        ItemBaublesGlasses item = new ItemBaublesGlasses();
        ItemStack stack = new ItemStack(item);
        assertTrue(item instanceof ItemGlasses);
        assertTrue(item instanceof IBauble);
        assertTrue(item instanceof IBaubleExpanded);
        assertArrayEquals(new String[] { "glasses" }, item.getBaubleTypes(null));
        item.onPlayerLoad(stack, null);
    }

    @Test
    void baublesApiCompatibilityShimProvidesOnPlayerLoad() throws Exception {
        Method onPlayerLoad = IBauble.class.getMethod("onPlayerLoad", ItemStack.class, EntityLivingBase.class);
        assertTrue(onPlayerLoad.isDefault(), "Compatibility IBauble must provide default onPlayerLoad");
        String location = IBauble.class.getProtectionDomain()
            .getCodeSource()
            .getLocation()
            .toString();
        assertFalse(
            location.contains("Baubles-Expanded"),
            "Project compatibility IBauble must shadow older embedded API copies on the runtime classpath");
        ItemBaublesGlasses item = new ItemBaublesGlasses();
        item.onPlayerLoad(new ItemStack(item), null);
    }

    @Test
    void dedicatedGlassesSlotTextureIsBundledForBaubles() throws Exception {
        try (InputStream stream = BaublesGlassesTest.class
            .getResourceAsStream("/assets/baubles/textures/items/empty_bauble_slot_glasses.png")) {
            assertTrue(stream != null && stream.read() >= 0, "Baubles glasses slot icon must be bundled");
        }
    }
}
