package com.mrfuzzihead.fuzziperipherals.content.player;

import java.lang.reflect.Method;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;

import cpw.mods.fml.common.Loader;

/**
 * Reflection-only GTNH Baubles-Expanded bridge. The inventory uses the common {@code BaublesApi}; slot
 * types use the expanded {@code BaubleExpandedSlots} API. Keeping both out of our constant pool means a
 * pack without Baubles can still load the player interface and the adapter.
 */
final class BaublesCompat {

    private BaublesCompat() {}

    static boolean isLoaded() {
        return Loader.isModLoaded("Baubles|Expanded") || Loader.isModLoaded("Baubles");
    }

    static IInventory getInventory(EntityPlayer player) {
        try {
            Class<?> api = Class.forName("baubles.api.BaublesApi");
            Method getBaubles = api.getMethod("getBaubles", EntityPlayer.class);
            Object value = getBaubles.invoke(null, player);
            return value instanceof IInventory ? (IInventory) value : null;
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            return null;
        }
    }

    static String getSlotType(int slot) {
        try {
            Class<?> slots = Class.forName("baubles.api.expanded.BaubleExpandedSlots");
            Method getSlotType = slots.getMethod("getSlotType", int.class);
            Object value = getSlotType.invoke(null, slot);
            return value instanceof String ? (String) value : "unknown";
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            return "unknown";
        }
    }
}
