package com.mrfuzzihead.fuzziperipherals.content.tool;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleCommandResult;

/** The player-like seam used by the Tool Manipulator. */
public interface IToolHostPlayer {

    FakePlayer asPlayer();

    World getWorld();

    double getX();

    double getY();

    double getZ();

    ItemStack getHeldItem();

    boolean isSneaking();

    ItemStack getItem(ITurtleAccess turtle);

    void setHeldItem(ItemStack stack);

    void load(ITurtleAccess turtle, int direction, boolean sneaking);

    void unload(ITurtleAccess turtle);

    void moveTowards(ForgeDirection direction, double distance);

    boolean interactWith(Entity entity);

    boolean finishUseItem(int duration);

    TurtleCommandResult attack(ITurtleAccess turtle, Entity hitEntity);

    TurtleCommandResult dig(ITurtleAccess turtle, int direction);
}
