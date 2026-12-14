package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import dan200.computercraft.shared.pocket.items.ItemPocketComputer;

/**
 * Resolves the online player holding a Pocket Computer by computer id.
 *
 * <p>
 * The binding is keyed by the ComputerCraft computer id stored in the pocket item, never by item-stack identity or
 * inventory slot. A normal player holds exactly one stack with that id. Two matching stacks, whether in one
 * inventory or split across players, are a creative copy and are rejected as ambiguous so one pocket computer
 * cannot grant two ownership sessions.
 * </p>
 */
public final class PocketComputers {

    private PocketComputers() {}

    /** Result of resolving the pocket-computer holder. */
    public static final class Resolution {

        public final EntityPlayerMP holder;
        public final boolean ambiguous;
        public final int matchingStacks;

        private Resolution(EntityPlayerMP holder, boolean ambiguous, int matchingStacks) {
            this.holder = holder;
            this.ambiguous = ambiguous;
            this.matchingStacks = matchingStacks;
        }

        public boolean resolved() {
            return holder != null && !ambiguous;
        }
    }

    /** @return the holder resolution for this computer id; never null */
    public static Resolution resolve(int computerId) {
        if (computerId <= 0) {
            return new Resolution(null, false, 0);
        }
        EntityPlayerMP holder = null;
        int matches = 0;
        for (EntityPlayerMP player : GlassesWearers.online()) {
            int count = countStacks(player, computerId);
            if (count > 0) {
                matches += count;
                holder = player;
            }
        }
        if (matches == 0) {
            return new Resolution(null, false, 0);
        }
        return new Resolution(holder, matches > 1, matches);
    }

    /** @return whether any online player holds a Pocket Computer with this id, even if the copies are ambiguous */
    public static boolean isPocketComputer(int computerId) {
        if (computerId <= 0) {
            return false;
        }
        for (EntityPlayerMP player : GlassesWearers.online()) {
            if (countStacks(player, computerId) > 0) {
                return true;
            }
        }
        return false;
    }

    /** Count the pocket-computer stacks with this id in one player's main inventory. */
    static int countStacks(EntityPlayerMP player, int computerId) {
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return 0;
        }
        return countStacks(java.util.Arrays.asList(player.inventory.mainInventory), computerId);
    }

    private static int countStacks(List<ItemStack> stacks, int computerId) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (stack != null && stack.getItem() instanceof ItemPocketComputer
                && ((ItemPocketComputer) stack.getItem()).getComputerID(stack) == computerId) {
                count++;
            }
        }
        return count;
    }
}
