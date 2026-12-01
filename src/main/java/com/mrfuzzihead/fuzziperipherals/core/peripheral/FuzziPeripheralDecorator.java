package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralDecorator;
import dan200.computercraft.api.peripheral.generic.GenericCombinedPeripheral;

/**
 * Extends a peripheral ComputerCraft already resolved.
 *
 * <p>
 * The base stays first, so a decorated chest remains an {@code inventory} (primary type and method collision winner)
 * while gaining our adapter methods. Module order is the contract: do not swap it without changing what existing Lua
 * programs see.
 * </p>
 */
public final class FuzziPeripheralDecorator implements IPeripheralDecorator {

    private final FuzziPeripheralProvider provider;

    public FuzziPeripheralDecorator(FuzziPeripheralProvider provider) {
        this.provider = provider;
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public IPeripheral decorate(World world, int x, int y, int z, int side, IPeripheral base) {
        if (world == null || base == null) {
            return base;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile == null || provider.isClaimed(tile)) {
            return base;
        }

        List<IPeripheral> modules = AdapterRegistry.modulesFor(tile, side);
        if (modules.isEmpty()) {
            return base;
        }

        List<IPeripheral> all = new ArrayList<>(modules.size() + 1);
        all.add(base);
        all.addAll(modules);
        return GenericCombinedPeripheral.create(all, tile);
    }
}
