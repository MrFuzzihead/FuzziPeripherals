package com.mrfuzzihead.fuzziperipherals.content.turtle;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.mrfuzzihead.fuzziperipherals.Config;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.api.turtle.TurtleVerb;

/** Feeds one eligible adult animal in the turtle's immediate area. */
public final class TurtleUpgradeFeeder implements ITurtleUpgrade {

    public static final int UPGRADE_ID = 409;

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.feeder.adjective";
    }

    @Override
    public TurtleUpgradeType getType() {
        return TurtleUpgradeType.Peripheral;
    }

    @Override
    public ItemStack getCraftingItem() {
        return Config.turtleFeederEnabled ? new ItemStack(Items.wheat) : null;
    }

    @Override
    public IPeripheral createPeripheral(ITurtleAccess turtle, TurtleSide side) {
        return new FeederPeripheral(turtle);
    }

    @Override
    public TurtleCommandResult useTool(ITurtleAccess turtle, TurtleSide side, TurtleVerb verb, int direction) {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ITurtleAccess turtle, TurtleSide side) {
        return Items.wheat.getIconIndex(new ItemStack(Items.wheat));
    }

    @Override
    public void update(ITurtleAccess turtle, TurtleSide side) {}
}
