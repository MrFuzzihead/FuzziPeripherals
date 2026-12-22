package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * Host-neutral context for one active neural module activation. It exposes the active host, owner identity, world,
 * neural computer, stable module ID, active state and bounded module data backed by the neural item NBT.
 *
 * <p>
 * Internal K0 seam for the neural module runtime; not a stable addon API. Contexts are invalidated synchronously when
 * their module stops; inactive contexts clear host/world/computer/item references and refuse data operations.
 * </p>
 */
public interface NeuralModuleContext {

    NeuralHost getHost();

    String getModuleId();

    String getOwnerId();

    String getOwner();

    World getWorld();

    NeuralComputer getComputer();

    boolean isActive();

    /** Maximum serialized data bytes allowed for this module. */
    int getMaxDataBytes();

    /** Returns a defensive copy of the installed physical module item stack, or null when absent/inactive. */
    default ItemStack getModuleStack() {
        return null;
    }

    /**
     * Atomically replaces only this module's installed item stack (and its NBT) while preserving unrelated module
     * entries and data. Returns false when inactive, absent or rejected by storage bounds/validation.
     */
    default boolean updateModuleStack(ItemStack moduleStack) {
        return false;
    }

    /** Returns a defensive copy of currently stored module data, or null when absent/inactive. */
    NBTTagCompound getData();

    /**
     * Persists bounded module data to the current neural item NBT and marks the owner inventory dirty for sync.
     * Null clears the module data.
     *
     * @return true when the validated data was persisted
     */
    boolean setData(NBTTagCompound data);
}
