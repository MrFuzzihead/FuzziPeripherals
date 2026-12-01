package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import java.util.List;

import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidHandler;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralProvider;
import dan200.computercraft.api.peripheral.generic.GenericCombinedPeripheral;

/**
 * Claims tiles we have an adapter for, and only those.
 *
 * <p>
 * Registration happens in {@code preInit}, so the provider is consulted before ComputerCraft 3.4's generic
 * {@code inventory}/{@code fluid_storage}/{@code energy_storage} provider. Tiles that already have a generic
 * capability are deliberately left for ComputerCraft and the decorator: claiming them here would require this
 * provider to reproduce the native module, which is exactly the mistake the plan avoids.
 * </p>
 */
public final class FuzziPeripheralProvider implements IPeripheralProvider {

    private final ClaimedTargets claimedTargets = new ClaimedTargets();

    @Override
    public IPeripheral getPeripheral(World world, int x, int y, int z, int side) {
        if (world == null) {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile == null) {
            return null;
        }

        // Leave CC-native generic capabilities (and anything with them) to ComputerCraft's provider, so its exact
        // inventory/fluid/energy method surface survives and our decorator can extend it.
        if (hasNativeGenericCapability(tile)) {
            return null;
        }

        List<IPeripheral> modules = AdapterRegistry.modulesFor(tile, side);
        if (modules.isEmpty()) {
            return null;
        }

        claimedTargets.add(tile);
        return GenericCombinedPeripheral.create(modules, tile);
    }

    boolean isClaimed(TileEntity tile) {
        return claimedTargets.contains(tile);
    }

    void release(TileEntity tile) {
        claimedTargets.remove(tile);
    }

    /**
     * CC resolves these tiles with a native module. Phase 2 will add inventory-preserving modules for machines that
     * need a custom type; until then, the decorator is the safe route.
     */
    static boolean hasNativeGenericCapability(TileEntity tile) {
        return tile instanceof IInventory || tile instanceof IFluidHandler;
    }

    /** Exposed for the game test: whether a tile would be claimed without actually building a peripheral. */
    public static boolean hasAdapter(TileEntity tile) {
        return tile != null && !AdapterRegistry.adaptersFor(tile.getClass())
            .isEmpty();
    }

}
