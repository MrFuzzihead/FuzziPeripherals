package com.mrfuzzihead.fuzziperipherals.client.turtle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import org.lwjgl.input.Keyboard;

import com.mrfuzzihead.fuzziperipherals.content.turtle.RidableTurtleEntity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-only input mapping for Ridable turtles. */
@SideOnly(Side.CLIENT)
public final class RidableTurtleInput {

    private static final ItemStack CARROT_ON_A_STICK = new ItemStack(Items.carrot_on_a_stick);
    private static final ItemStack STICK = new ItemStack(Items.stick);

    private RidableTurtleInput() {}

    public static boolean wantsToRide() {
        if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)) {
            return true;
        }
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player == null) {
            return false;
        }
        ItemStack held = player.getHeldItem();
        return held != null && (held.isItemEqual(CARROT_ON_A_STICK) || held.isItemEqual(STICK));
    }

    public static int requestedMovement(Entity riddenBy) {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player == null || riddenBy != player || Minecraft.getMinecraft().currentScreen != null) {
            return -1;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_W)) {
            return RidableTurtleEntity.ACTION_FORWARD;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_D)) {
            return RidableTurtleEntity.ACTION_TURN_RIGHT;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_A)) {
            return RidableTurtleEntity.ACTION_TURN_LEFT;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_S)) {
            return RidableTurtleEntity.ACTION_DESCEND;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_X)) {
            return RidableTurtleEntity.ACTION_ASCEND;
        }
        return -1;
    }
}
