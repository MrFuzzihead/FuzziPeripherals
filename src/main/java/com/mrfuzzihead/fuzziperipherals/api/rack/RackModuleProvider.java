package com.mrfuzzihead.fuzziperipherals.api.rack;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Creates a rack module for an explicitly registered block/item. */
@FunctionalInterface
public interface RackModuleProvider {

    /**
     * @return a module handle, or {@code null} when the stack is not a supported module.
     */
    @Nullable
    RackModuleHandle create(ItemStack stack, World world, int x, int y, int z);
}
