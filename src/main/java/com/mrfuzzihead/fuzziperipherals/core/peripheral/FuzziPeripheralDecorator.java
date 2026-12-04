package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralDecorator;
import dan200.computercraft.api.peripheral.PeripheralTypes;
import dan200.computercraft.api.peripheral.generic.GenericCombinedPeripheral;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;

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
    private final Map<TileEntity, CachedPeripheral[]> cache = Collections
        .synchronizedMap(new WeakHashMap<TileEntity, CachedPeripheral[]>());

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
        if (tile == null || tile instanceof TileComputerBase || provider.isClaimed(tile)) {
            return base;
        }

        List<IPeripheral> modules = AdapterRegistry.modulesFor(tile, side);
        if (modules.isEmpty()) {
            return base;
        }

        List<IPeripheral> all = new ArrayList<>(modules.size() + 1);
        all.add(base);
        all.addAll(modules);
        IPeripheral decorated = GenericCombinedPeripheral.create(all, tile);

        String signature = signature(decorated);
        CachedPeripheral[] sides = cache.computeIfAbsent(tile, key -> new CachedPeripheral[6]);
        if (side >= 0 && side < sides.length) {
            CachedPeripheral cached = sides[side];
            if (cached != null && cached.signature.equals(signature)) {
                IPeripheral previous = cached.peripheral.get();
                if (previous != null) {
                    return previous;
                }
            }
            sides[side] = new CachedPeripheral(signature, decorated);
        }
        return decorated;
    }

    /**
     * Returning a stable object for an unchanged method/type surface matters: ComputerCraft asks the modem/computer
     * neighbour path for the peripheral repeatedly, and a fresh object whose {@code equals} is not perfectly stable
     * would queue an attach/detach task every time. The signature lets us keep the previous wrapper while still
     * rebuilding when a capability or method set changes.
     */
    private static String signature(IPeripheral peripheral) {
        return Arrays.toString(PeripheralTypes.typesOf(peripheral)) + "|"
            + Arrays.toString(peripheral.getMethodNames());
    }

    private static final class CachedPeripheral {

        private final String signature;
        private final WeakReference<IPeripheral> peripheral;

        private CachedPeripheral(String signature, IPeripheral peripheral) {
            this.signature = signature;
            this.peripheral = new WeakReference<>(peripheral);
        }
    }
}
