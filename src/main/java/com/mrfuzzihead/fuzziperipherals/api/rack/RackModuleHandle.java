package com.mrfuzzihead.fuzziperipherals.api.rack;

import net.minecraft.tileentity.TileEntity;

import dan200.computercraft.api.peripheral.IPeripheral;

/** One detached-safe peripheral module created for a rack slot. */
public interface RackModuleHandle {

    IPeripheral getPeripheral();

    /**
     * Tile backing the peripheral, if any. It is used for NBT persistence and optional ticking.
     */
    TileEntity getTileEntity();

    /**
     * Whether the rack should call {@link TileEntity#updateEntity()} while loaded.
     */
    default boolean isTickable() {
        return getTileEntity() != null;
    }
}
