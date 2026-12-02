package com.mrfuzzihead.fuzziperipherals.content.environment;

import java.util.Collections;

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
 * The environment sensor turtle upgrade. Uses the same adapter as the block.
 */
public final class TurtleUpgradeEnvironmentSensor implements ITurtleUpgrade {

    public static final int UPGRADE_ID = 410;

    private static final ComposedAdapter ENVIRONMENT = MethodComposer.compose(new EnvironmentAdapter());

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.environment_sensor.adjective";
    }

    @Override
    public TurtleUpgradeType getType() {
        return TurtleUpgradeType.Peripheral;
    }

    @Override
    public ItemStack getCraftingItem() {
        return ContentRegistry.environmentSensor == null ? null
            : new ItemStack(ContentRegistry.environmentSensor, 1, 0);
    }

    @Override
    public IPeripheral createPeripheral(ITurtleAccess turtle, TurtleSide side) {
        return new AdapterPeripheral(
            Collections.singletonList(ENVIRONMENT),
            new EnvironmentTurtleEnvironment(turtle),
            turtle.getDirection());
    }

    @Override
    public TurtleCommandResult useTool(ITurtleAccess turtle, TurtleSide side, TurtleVerb verb, int direction) {
        return null;
    }

    @Override
    public IIcon getIcon(ITurtleAccess turtle, TurtleSide side) {
        return ContentRegistry.environmentSensor == null ? null : ContentRegistry.environmentSensor.getIcon(0, 0);
    }

    @Override
    public void update(ITurtleAccess turtle, TurtleSide side) {
        // All environment data is read on demand.
    }
}
