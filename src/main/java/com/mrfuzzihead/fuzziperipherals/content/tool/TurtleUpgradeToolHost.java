package com.mrfuzzihead.fuzziperipherals.content.tool;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.api.turtle.TurtleVerb;

/**
 * Gripping Tool Host: makes the normal turtle tool actions use the selected item.
 */
public class TurtleUpgradeToolHost implements ITurtleUpgrade {

    public static final int UPGRADE_ID = 400;

    protected static final Map<ITurtleAccess, ToolHostPlayer> PLAYERS = new WeakHashMap<>();

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.tool_host.adjective";
    }

    @Override
    public TurtleUpgradeType getType() {
        return TurtleUpgradeType.Tool;
    }

    @Override
    public ItemStack getCraftingItem() {
        return ContentRegistry.toolHost == null ? null : new ItemStack(ContentRegistry.toolHost, 1, 0);
    }

    @Override
    public IPeripheral createPeripheral(ITurtleAccess turtle, TurtleSide side) {
        return null;
    }

    @Override
    public TurtleCommandResult useTool(ITurtleAccess turtle, TurtleSide side, TurtleVerb verb, int direction) {
        if (!Config.toolHostEnabled && !Config.toolManipulatorEnabled) {
            return TurtleCommandResult.failure("Tool Host is disabled");
        }

        ToolHostPlayer player = getPlayer(turtle);
        player.load(turtle, direction, false);
        try {
            switch (verb) {
                case Attack:
                    return player.attack(turtle, direction);
                case Dig:
                    return player.dig(turtle, direction);
                default:
                    return TurtleCommandResult.failure("Unsupported tool action");
            }
        } finally {
            player.unload(turtle);
        }
    }

    public static ToolHostPlayer getPlayer(ITurtleAccess turtle) {
        ToolHostPlayer player = PLAYERS.get(turtle);
        if (player == null || player.worldObj != turtle.getWorld()) {
            player = new ToolHostPlayer(turtle);
            PLAYERS.put(turtle, player);
        }
        return player;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ITurtleAccess turtle, TurtleSide side) {
        return ContentRegistry.toolHost == null ? null : ContentRegistry.toolHost.getIconFromDamage(0);
    }

    @Override
    public void update(ITurtleAccess turtle, TurtleSide side) {}
}
