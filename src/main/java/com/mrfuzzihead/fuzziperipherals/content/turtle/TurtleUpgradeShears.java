package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Facing;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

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
import dan200.computercraft.shared.util.InventoryUtil;
import dan200.computercraft.shared.util.WorldUtil;

/** Cheap standalone shears action, for players who do not want the Tool Host's general tool behavior. */
public class TurtleUpgradeShears implements ITurtleUpgrade {

    public static final int UPGRADE_ID = 408;

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.shears.adjective";
    }

    @Override
    public TurtleUpgradeType getType() {
        return TurtleUpgradeType.Tool;
    }

    @Override
    public ItemStack getCraftingItem() {
        return Config.turtleShearsEnabled ? new ItemStack(Items.shears) : null;
    }

    @Override
    public IPeripheral createPeripheral(ITurtleAccess turtle, TurtleSide side) {
        return null;
    }

    @Override
    public TurtleCommandResult useTool(ITurtleAccess turtle, TurtleSide side, TurtleVerb verb, int direction) {
        if (!Config.turtleShearsEnabled) {
            return TurtleCommandResult.failure("Shears upgrade is disabled");
        }
        if (verb == TurtleVerb.Attack) {
            return shearEntity(turtle, direction);
        }
        if (verb == TurtleVerb.Dig) {
            return shearBlock(turtle, direction);
        }
        return TurtleCommandResult.failure("Unsupported shears action");
    }

    private static TurtleCommandResult shearEntity(ITurtleAccess turtle, int direction) {
        World world = turtle.getWorld();
        int x = turtle.getPosition().posX + Facing.offsetsXForSide[direction];
        int y = turtle.getPosition().posY + Facing.offsetsYForSide[direction];
        int z = turtle.getPosition().posZ + Facing.offsetsZForSide[direction];
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D);
        Entity closest = null;
        double closestDistance = Double.MAX_VALUE;
        Vec3 from = Vec3.createVectorHelper(
            turtle.getPosition().posX + 0.5D,
            turtle.getPosition().posY + 0.5D,
            turtle.getPosition().posZ + 0.5D);
        for (Entity entity : (List<Entity>) world.getEntitiesWithinAABB(Entity.class, area)) {
            if (!(entity instanceof IShearable) || !entity.isEntityAlive()) {
                continue;
            }
            IShearable shearable = (IShearable) entity;
            ItemStack shears = new ItemStack(Items.shears);
            if (!shearable.isShearable(shears, world, (int) entity.posX, (int) entity.posY, (int) entity.posZ)) {
                continue;
            }
            double distance = from.squareDistanceTo(entity.posX, entity.posY, entity.posZ);
            if (distance < closestDistance) {
                closest = entity;
                closestDistance = distance;
            }
        }
        if (closest == null) {
            return TurtleCommandResult.failure("Nothing to shear here");
        }
        ItemStack shears = new ItemStack(Items.shears);
        List<ItemStack> drops = ((IShearable) closest)
            .onSheared(shears, world, (int) closest.posX, (int) closest.posY, (int) closest.posZ, 0);
        storeDrops(turtle, drops);
        return TurtleCommandResult.success();
    }

    private static TurtleCommandResult shearBlock(ITurtleAccess turtle, int direction) {
        // The Tool Host's fake player handles shears-specific block drops, protection and item storage.
        com.mrfuzzihead.fuzziperipherals.content.tool.ToolHostPlayer player = new com.mrfuzzihead.fuzziperipherals.content.tool.ToolHostPlayer(
            turtle);
        int selected = turtle.getSelectedSlot();
        ItemStack original = turtle.getInventory()
            .getStackInSlot(selected);
        player.load(turtle, direction, false);
        player.setHeldItem(new ItemStack(Items.shears));
        try {
            return player.dig(turtle, direction, false);
        } finally {
            player.setHeldItem(original);
            player.unload(turtle);
        }
    }

    private static void storeDrops(ITurtleAccess turtle, List<ItemStack> drops) {
        if (drops == null) {
            return;
        }
        for (ItemStack drop : drops) {
            if (drop == null || drop.stackSize <= 0) {
                continue;
            }
            ItemStack remainder = InventoryUtil.storeItems(
                drop,
                turtle.getInventory(),
                0,
                turtle.getInventory()
                    .getSizeInventory(),
                turtle.getSelectedSlot());
            if (remainder != null) {
                WorldUtil.dropItemStack(
                    remainder,
                    turtle.getWorld(),
                    turtle.getPosition().posX,
                    turtle.getPosition().posY,
                    turtle.getPosition().posZ,
                    Facing.oppositeSide[turtle.getDirection()]);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ITurtleAccess turtle, TurtleSide side) {
        return Items.shears.getIconIndex(new ItemStack(Items.shears));
    }

    @Override
    public void update(ITurtleAccess turtle, TurtleSide side) {}
}
