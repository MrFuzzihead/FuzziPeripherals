package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;

/**
 * Reflection-only Baubles Expanded bridge for the neural interface: prefers an assigned dedicated brain slot,
 * otherwise the assigned head slot. The vanilla helmet/armor slot is never used and Baubles remains optional.
 */
public final class BaublesNeuralCompat {

    public static final String BRAIN_SLOT_TYPE = "brain";
    public static final String HEAD_SLOT_TYPE = "head";

    private static final String EXPANDED_MOD_ID = "Baubles|Expanded";
    private static volatile int[] cachedBrainIndexes;
    private static volatile int[] cachedHeadIndexes;

    private BaublesNeuralCompat() {}

    public static boolean isAvailable() {
        return isExpandedAvailable();
    }

    public static boolean isExpandedAvailable() {
        return isModLoaded(EXPANDED_MOD_ID);
    }

    private static boolean isModLoaded(String modId) {
        try {
            return Loader.isModLoaded(modId);
        } catch (RuntimeException | LinkageError ignored) {
            // Unit tests run outside the FML launcher and have no Loader instance.
            return false;
        }
    }

    /** Registers the dedicated brain slot type when Baubles Expanded is available. */
    public static void registerSlot() {
        if (!isExpandedAvailable()) {
            return;
        }
        try {
            Class<?> slots = Class.forName("baubles.api.expanded.BaubleExpandedSlots");
            Method register = slots.getMethod("tryRegisterType", String.class);
            register.invoke(null, BRAIN_SLOT_TYPE);
            Method assign = slots.getMethod("tryAssignSlotsUpToMinimum", String.class, int.class);
            assign.invoke(null, BRAIN_SLOT_TYPE, 1);
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            // Baubles is optional; if a dedicated brain slot cannot be used, head-slot resolution remains the fallback.
        }
        resetForTest();
    }

    /** The slot type the item advertises: brain when assigned, otherwise the head fallback. */
    public static String advertisedSlotType() {
        return preferredSlotType(brainSlotIndexes(), headSlotIndexes());
    }

    public static boolean hasNeuralSlot() {
        return neuralSlotIndexes().length > 0;
    }

    /** Resolves a worn neural item from assigned brain slots first, then head slots. */
    public static ItemStack getNeural(EntityPlayer player) {
        if (player == null || !isExpandedAvailable()) {
            return null;
        }
        IInventory inventory = getInventory(player);
        if (inventory == null) {
            return null;
        }
        for (int slot : neuralSlotIndexes()) {
            if (slot < 0 || slot >= inventory.getSizeInventory()) {
                continue;
            }
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && stack.getItem() instanceof ItemNeuralInterface) {
                return stack;
            }
        }
        return null;
    }

    public static void setNeural(EntityPlayer player, ItemStack stack) {
        if (player == null || !isExpandedAvailable()) {
            return;
        }
        IInventory inventory = getInventory(player);
        if (inventory == null) {
            return;
        }
        int[] slots = neuralSlotIndexes();
        if (slots.length == 0 || slots[0] < 0 || slots[0] >= inventory.getSizeInventory()) {
            return;
        }
        inventory.setInventorySlotContents(slots[0], stack);
    }

    static String preferredSlotType(int[] brainIndexes, int[] headIndexes) {
        if (brainIndexes != null && brainIndexes.length > 0) {
            return BRAIN_SLOT_TYPE;
        }
        return HEAD_SLOT_TYPE;
    }

    /** Returns brain slot indexes in order followed by any distinct head slot indexes. */
    static int[] rankSlotIndexes(int[] brainIndexes, int[] headIndexes) {
        List<Integer> result = new ArrayList<>();
        appendDistinct(result, brainIndexes);
        appendDistinct(result, headIndexes);
        int[] indexes = new int[result.size()];
        for (int i = 0; i < indexes.length; i++) {
            indexes[i] = result.get(i);
        }
        return indexes;
    }

    public static void resetForTest() {
        cachedBrainIndexes = null;
        cachedHeadIndexes = null;
    }

    private static void appendDistinct(List<Integer> result, int[] source) {
        if (source == null) {
            return;
        }
        for (int value : source) {
            if (value >= 0 && !result.contains(value)) {
                result.add(value);
            }
        }
    }

    private static int[] neuralSlotIndexes() {
        return rankSlotIndexes(brainSlotIndexes(), headSlotIndexes());
    }

    private static int[] brainSlotIndexes() {
        if (!isExpandedAvailable()) {
            return new int[0];
        }
        int[] cached = cachedBrainIndexes;
        if (cached == null) {
            cached = assignedSlotIndexes(BRAIN_SLOT_TYPE);
            cachedBrainIndexes = cached;
        }
        return cached;
    }

    private static int[] headSlotIndexes() {
        if (!isExpandedAvailable()) {
            return new int[0];
        }
        int[] cached = cachedHeadIndexes;
        if (cached == null) {
            cached = assignedSlotIndexes(HEAD_SLOT_TYPE);
            cachedHeadIndexes = cached;
        }
        return cached;
    }

    private static int[] assignedSlotIndexes(String slotType) {
        try {
            Class<?> slots = Class.forName("baubles.api.expanded.BaubleExpandedSlots");
            Method getIndexes = slots.getMethod("getIndexesOfAssignedSlotsOfType", String.class);
            Object value = getIndexes.invoke(null, slotType);
            if (value instanceof int[]) {
                return ((int[]) value).clone();
            }
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            // Missing optional Baubles API or unavailable slot data: resolve as no slot.
        }
        return new int[0];
    }

    static IInventory getInventoryForScan(EntityPlayer player) {
        return player == null || !isExpandedAvailable() ? null : getInventory(player);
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
}
