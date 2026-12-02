package com.mrfuzzihead.fuzziperipherals.content.tool;

import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.IExtendedTurtleUpgrade;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;

/** Manipulative upgrade: Tool Host plus a programmable tool_manipulator peripheral. */
public class TurtleUpgradeToolManipulator extends TurtleUpgradeToolHost implements IExtendedTurtleUpgrade {

    public static final int UPGRADE_ID = 401;

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.tool_manipulator.adjective";
    }

    @Override
    public TurtleUpgradeType getType() {
        return TurtleUpgradeType.Tool;
    }

    @Override
    public ItemStack getCraftingItem() {
        return ContentRegistry.toolHost == null ? null : new ItemStack(ContentRegistry.toolHost, 1, 1);
    }

    @Override
    public IPeripheral createPeripheral(ITurtleAccess turtle, TurtleSide side) {
        return new ToolManipulatorPeripheral(turtle, getPlayer(turtle), side);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ITurtleAccess turtle, TurtleSide side) {
        return ContentRegistry.toolHost == null ? null : ContentRegistry.toolHost.getIconFromDamage(1);
    }

    @Override
    public void upgradeChanged(ITurtleAccess turtle, TurtleSide side, ITurtleUpgrade oldUpgrade,
        ITurtleUpgrade newUpgrade) {}

    @Override
    public boolean alsoPeripheral() {
        return true;
    }
}
