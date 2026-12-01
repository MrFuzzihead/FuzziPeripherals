package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.tileentity.TileEntity;

/**
 * Tiles the provider already claimed, so the decorator does not append the same adapter twice.
 *
 * <p>
 * A {@link WeakHashMap} is deliberate: a tile that unloads must not be kept alive by this bookkeeping. Lookups happen
 * on the server thread, but the map is synchronized because a client-side resolution can run elsewhere.
 * </p>
 */
final class ClaimedTargets {

    private final Map<TileEntity, Boolean> targets = Collections.synchronizedMap(new WeakHashMap<>());

    void add(TileEntity tile) {
        targets.put(tile, Boolean.TRUE);
    }

    boolean contains(TileEntity tile) {
        return targets.containsKey(tile);
    }

    void remove(TileEntity tile) {
        targets.remove(tile);
    }

    void clear() {
        targets.clear();
    }
}
