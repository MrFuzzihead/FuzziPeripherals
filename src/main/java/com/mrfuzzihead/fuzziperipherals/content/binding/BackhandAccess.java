package com.mrfuzzihead.fuzziperipherals.content.binding;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Direct Backhand API hand backend, loaded only when the Backhand mod is present. */
final class BackhandAccess implements HeldHands.Access {

    @Override
    public HeldHand activeHand(EntityPlayer player) {
        return BackhandHands.isUsingOffhand(player) ? HeldHand.OFF_HAND : HeldHand.MAIN_HAND;
    }

    @Override
    public ItemStack mainStack(EntityPlayer player) {
        return BackhandHands.mainhand(player);
    }

    @Override
    public ItemStack offStack(EntityPlayer player) {
        return BackhandHands.offhand(player);
    }

    @Override
    public void registerOffhandPriority(Class<? extends Item> itemClass) {
        BackhandHands.registerOffhandPriority(itemClass);
    }

    @Override
    public void setOffStack(EntityPlayer player, ItemStack stack) {
        BackhandHands.setOffhand(player, stack);
    }
}
