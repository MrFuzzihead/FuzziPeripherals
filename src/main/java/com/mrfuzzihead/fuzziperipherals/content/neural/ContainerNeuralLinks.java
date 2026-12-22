package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

/** Owner-only, slotless Neural Links container. All pairing actions are handled by live server messages. */
public final class ContainerNeuralLinks extends Container {

    private final EntityPlayer player;

    public ContainerNeuralLinks(EntityPlayer player) {
        if (player == null) {
            throw new IllegalArgumentException("Neural Links container needs a player");
        }
        this.player = player;
    }

    public EntityPlayer getPlayer() {
        return player;
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        if (playerIn == null) {
            return false;
        }
        if (playerIn.worldObj != null && playerIn.worldObj.isRemote) {
            return true;
        }
        return NeuralLinkService.canUseLinks(playerIn);
    }
}
