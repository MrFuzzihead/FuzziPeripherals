package com.mrfuzzihead.fuzziperipherals.content.binding;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Item-level binding contract used by the held-item interaction layer. Implementations put their own binding rules
 * here; the generic layer resolves both hands (main/offhand) and right-click routing without knowing item types.
 *
 * <p>
 * Server methods perform mutations and chat feedback. The predicate methods are side-safe so the client can consume a
 * right-click without mutating NBT and the server can validate the same interaction before committing it.
 * </p>
 */
public interface BindableItem {

    /** Whether this stack has a block target at the coordinates. Safe on both sides. */
    boolean canBindBlock(ItemStack stack, EntityPlayer player, World world, int x, int y, int z);

    /** Server-side block binding. Return true when the interaction was consumed. */
    boolean bindBlock(ItemStack stack, EntityPlayer player, World world, int x, int y, int z);

    /** Whether this held source can bind to the stack in the other hand while sneaking. Safe on both sides. */
    boolean canBindHeld(ItemStack stack, EntityPlayer player, HeldStack target);

    /** Server-side held pairing. Return true when the interaction was consumed. */
    boolean bindHeld(ItemStack stack, EntityPlayer player, World world, HeldStack target);

    /** Return the player's worn stack of this bindable item, or null. Used for held-target shortcuts. */
    default ItemStack wornStack(EntityPlayer player) {
        return null;
    }
}
