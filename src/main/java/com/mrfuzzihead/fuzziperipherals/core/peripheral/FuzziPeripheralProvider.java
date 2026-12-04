package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidHandler;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;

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

        // A native inventory is left to CC unless it is one of the machine tiles we deliberately claim below.
        // Calling CC's resolver from our provider would recurse; instead we preserve its native inventory module
        // explicitly in the claimed composite.
        if (hasNativeGenericCapability(tile) && !isClaimedMachine(tile)) {
            return null;
        }

        List<IPeripheral> modules = new ArrayList<>();
        if (tile instanceof IInventory && isClaimedMachine(tile)) {
            modules.add(new dan200.computercraft.shared.peripheral.inventory.InventoryPeripheral(tile));
        }
        modules.addAll(AdapterRegistry.modulesFor(tile, side));
        if (modules.isEmpty() || (modules.size() == 1 && tile instanceof IInventory)) {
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

    /** Native CC capability modules are preserved by claiming the machine with an explicit inventory module. */
    static boolean hasNativeGenericCapability(TileEntity tile) {
        return tile instanceof IInventory || tile instanceof IFluidHandler || hasNativeEnergyCapability(tile);
    }

    private static boolean hasNativeEnergyCapability(TileEntity tile) {
        try {
            for (dan200.computercraft.api.peripheral.generic.IEnergyAdapterFactory factory : dan200.computercraft.ComputerCraft
                .getEnergyAdapterFactories()) {
                if (factory.tryAdapt(tile) != null) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
            // An energy API may be absent or not initialized yet; leave the tile to the normal provider path.
        }
        return false;
    }

    private static boolean isClaimedMachine(TileEntity tile) {
        if (!(tile instanceof TileEntityFurnace) && !(tile instanceof TileEntityBrewingStand)) {
            return false;
        }
        for (ComposedAdapter adapter : AdapterRegistry.adaptersFor(tile.getClass())) {
            if ("machine".equals(adapter.getType())) {
                return true;
            }
        }
        return false;
    }

    /** Exposed for the game test: whether a tile would be claimed without actually building a peripheral. */
    public static boolean hasAdapter(TileEntity tile) {
        return tile != null && !AdapterRegistry.adaptersFor(tile.getClass())
            .isEmpty();
    }

}
