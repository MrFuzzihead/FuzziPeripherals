package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.lang.reflect.Method;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;

import cpw.mods.fml.common.Loader;

/** Reflection-only Baubles Expanded bridge for the dedicated glasses slot; keeps Baubles optional. */
public final class BaublesGlassesCompat {

    static final String SLOT_TYPE = "glasses";
    private static final String EXPANDED_MOD_ID = "Baubles|Expanded";
    private static final String LEGACY_MOD_ID = "Baubles";
    private static volatile int[] cachedSlotIndexes;

    private BaublesGlassesCompat() {}

    public static boolean isAvailable() {
        return Config.glassesBaublesEnabled && (isModLoaded(EXPANDED_MOD_ID) || isModLoaded(LEGACY_MOD_ID));
    }

    public static boolean isExpandedAvailable() {
        return Config.glassesBaublesEnabled && isModLoaded(EXPANDED_MOD_ID);
    }

    private static boolean isModLoaded(String modId) {
        try {
            return Loader.isModLoaded(modId);
        } catch (RuntimeException | LinkageError ignored) {
            // Unit tests run outside the FML launcher and have no Loader instance.
            return false;
        }
    }

    public static void registerSlot() {
        if (!isExpandedAvailable()) {
            return;
        }
        try {
            Class<?> slots = Class.forName("baubles.api.expanded.BaubleExpandedSlots");
            Method register = slots.getMethod("tryRegisterType", String.class);
            register.invoke(null, SLOT_TYPE);
            Method assign = slots.getMethod("tryAssignSlotsUpToMinimum", String.class, int.class);
            assign.invoke(null, SLOT_TYPE, 1);
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            // Baubles is optional; leave the helmet fallback available if the API cannot be used.
        }
    }

    public static ItemStack getGlasses(EntityPlayer player) {
        if (player == null || !isAvailable()) {
            return null;
        }
        IInventory inventory = getInventory(player);
        if (inventory == null) {
            return null;
        }
        for (int slot : glassesSlotIndexes()) {
            if (slot < 0 || slot >= inventory.getSizeInventory()) {
                continue;
            }
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && stack.getItem() instanceof ItemGlasses) {
                return stack;
            }
        }
        return null;
    }

    public static boolean hasGlassesSlot() {
        return glassesSlotIndexes().length > 0;
    }

    public static void resetForTest() {
        cachedSlotIndexes = null;
    }

    private static IInventory getInventory(EntityPlayer player) {
        try {
            Class<?> api = Class.forName("baubles.api.BaublesApi");
            Method getBaubles = api.getMethod("getBaubles", EntityPlayer.class);
            Object value = getBaubles.invoke(null, player);
            return value instanceof IInventory ? (IInventory) value : null;
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            return null;
        }
    }

    private static int[] glassesSlotIndexes() {
        int[] cached = cachedSlotIndexes;
        if (cached != null) {
            return cached;
        }
        int[] resolved = new int[0];
        if (isAvailable()) {
            try {
                Class<?> slots = Class.forName("baubles.api.expanded.BaubleExpandedSlots");
                Method getIndexes = slots.getMethod("getIndexesOfAssignedSlotsOfType", String.class);
                Object value = getIndexes.invoke(null, SLOT_TYPE);
                if (value instanceof int[]) {
                    resolved = (int[]) value;
                }
            } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
                // Legacy Baubles or an unavailable expanded API: use the helmet fallback.
            }
        }
        cachedSlotIndexes = resolved;
        return resolved;
    }
}
