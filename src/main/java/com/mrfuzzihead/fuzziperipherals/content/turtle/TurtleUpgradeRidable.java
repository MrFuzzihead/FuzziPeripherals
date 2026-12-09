package com.mrfuzzihead.fuzziperipherals.content.turtle;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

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

/** Ridable turtle upgrade: spawns a mount entity and exposes the ridable peripheral. */
public final class TurtleUpgradeRidable implements ITurtleUpgrade {

    public static final int UPGRADE_ID = 421;

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.ridable.adjective";
    }

    @Override
    public TurtleUpgradeType getType() {
        return TurtleUpgradeType.Peripheral;
    }

    @Override
    public ItemStack getCraftingItem() {
        return Config.turtleRidableEnabled ? new ItemStack(Items.saddle) : null;
    }

    @Override
    public IPeripheral createPeripheral(ITurtleAccess turtle, TurtleSide side) {
        return new RidableTurtlePeripheral(turtle, side);
    }

    @Override
    public TurtleCommandResult useTool(ITurtleAccess turtle, TurtleSide side, TurtleVerb verb, int direction) {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ITurtleAccess turtle, TurtleSide side) {
        return Items.saddle.getIconIndex(new ItemStack(Items.saddle));
    }

    @Override
    public void update(ITurtleAccess turtle, TurtleSide side) {
        if (!Config.turtleRidableEnabled) {
            return;
        }
        World world = turtle.getWorld();
        if (world == null || world.isRemote) {
            return;
        }
        if (findFor(turtle) != null) {
            return;
        }
        RidableTurtleEntity entity = new RidableTurtleEntity(world);
        entity.setTurtle(turtle);
        entity
            .setPosition(turtle.getPosition().posX + 0.5D, turtle.getPosition().posY, turtle.getPosition().posZ + 0.5D);
        world.spawnEntityInWorld(entity);
    }

    public static RidableTurtleEntity findFor(ITurtleAccess turtle) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            turtle.getPosition().posX - 1,
            turtle.getPosition().posY - 1,
            turtle.getPosition().posZ - 1,
            turtle.getPosition().posX + 2,
            turtle.getPosition().posY + 2,
            turtle.getPosition().posZ + 2);
        @SuppressWarnings("unchecked")
        List<RidableTurtleEntity> entities = turtle.getWorld()
            .getEntitiesWithinAABB(RidableTurtleEntity.class, box);
        for (RidableTurtleEntity entity : entities) {
            if (entity.belongsTo(turtle)) {
                return entity;
            }
        }
        return null;
    }

    public static Entity nearestMountable(ITurtleAccess turtle, double range) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            turtle.getPosition().posX - range,
            turtle.getPosition().posY - range,
            turtle.getPosition().posZ - range,
            turtle.getPosition().posX + range + 1,
            turtle.getPosition().posY + range + 1,
            turtle.getPosition().posZ + range + 1);
        @SuppressWarnings("unchecked")
        List<Entity> entities = turtle.getWorld()
            .getEntitiesWithinAABB(Entity.class, box);
        for (Entity entity : entities) {
            if (entity.isEntityAlive() && !(entity instanceof RidableTurtleEntity)) {
                return entity;
            }
        }
        return null;
    }
}
