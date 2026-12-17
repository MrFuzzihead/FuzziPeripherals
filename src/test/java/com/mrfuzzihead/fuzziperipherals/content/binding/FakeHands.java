package com.mrfuzzihead.fuzziperipherals.content.binding;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Test hand backend that simulates Backhand's offhand without loading Backhand mixins. */
final class FakeHands implements HeldHands.Access {

    final ItemStack mainStack;
    final ItemStack offStack;
    final HeldHand activeHand;
    Class<? extends Item> registeredPriority;
    int registrationCount;

    FakeHands(ItemStack mainStack, ItemStack offStack, HeldHand activeHand) {
        this.mainStack = mainStack;
        this.offStack = offStack;
        this.activeHand = activeHand == null ? HeldHand.MAIN_HAND : activeHand;
    }

    @Override
    public HeldHand activeHand(EntityPlayer player) {
        return activeHand;
    }

    @Override
    public ItemStack mainStack(EntityPlayer player) {
        return mainStack;
    }

    @Override
    public ItemStack offStack(EntityPlayer player) {
        return offStack;
    }

    @Override
    public void registerOffhandPriority(Class<? extends Item> itemClass) {
        registeredPriority = itemClass;
        registrationCount++;
    }
}
