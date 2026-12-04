package com.mrfuzzihead.fuzziperipherals.content.sensor;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterPeripheral;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.MethodComposer;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.api.turtle.TurtleVerb;

/**
 * The sensor turtle upgrade. It reuses the exact {@link SensorAdapter} used by the block; only the environment
 * (position/range/NBT) differs.
 */
public final class TurtleUpgradeSensor implements ITurtleUpgrade {

    public static final int UPGRADE_ID = 402;

    private static final ComposedAdapter SENSOR = MethodComposer.compose(new SensorAdapter());
    private final Map<ITurtleAccess, Map<TurtleSide, TurtleSensorEnvironment>> environments = new WeakHashMap<>();

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.sensor.adjective";
    }

    @Override
    public TurtleUpgradeType getType() {
        return TurtleUpgradeType.Peripheral;
    }

    @Override
    public ItemStack getCraftingItem() {
        return ContentRegistry.sensor == null ? null : new ItemStack(ContentRegistry.sensor, 1, 0);
    }

    @Override
    public IPeripheral createPeripheral(ITurtleAccess turtle, TurtleSide side) {
        return new AdapterPeripheral(
            Collections.singletonList(SENSOR),
            environment(turtle, side),
            turtle.getDirection());
    }

    @Override
    public TurtleCommandResult useTool(ITurtleAccess turtle, TurtleSide side, TurtleVerb verb, int direction) {
        return null;
    }

    @Override
    public IIcon getIcon(ITurtleAccess turtle, TurtleSide side) {
        return ContentRegistry.sensor == null ? null : ContentRegistry.sensor.getIcon(0, 0);
    }

    @Override
    public void update(ITurtleAccess turtle, TurtleSide side) {
        if (turtle.getWorld() != null && !turtle.getWorld().isRemote) {
            SensorEvents.tick(environment(turtle, side));
        }
    }

    private TurtleSensorEnvironment environment(ITurtleAccess turtle, TurtleSide side) {
        synchronized (environments) {
            Map<TurtleSide, TurtleSensorEnvironment> sides = environments
                .computeIfAbsent(turtle, key -> new EnumMap<>(TurtleSide.class));
            return sides.computeIfAbsent(side, key -> new TurtleSensorEnvironment(turtle, key));
        }
    }
}
