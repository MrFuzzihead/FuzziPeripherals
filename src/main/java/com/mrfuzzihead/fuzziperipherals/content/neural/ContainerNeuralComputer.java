package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

import dan200.computercraft.shared.computer.inventory.IContainerComputer;

/** Slotless server container for an active neural terminal; validation is rechecked every tick by Forge. */
public final class ContainerNeuralComputer extends Container implements IContainerComputer {

    private final int instanceId;

    public ContainerNeuralComputer(EntityPlayer player, int instanceId) {
        this.instanceId = instanceId;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return NeuralTerminalService.canUseContainer(player, instanceId);
    }

    @Override
    public int getInstanceID() {
        return instanceId;
    }
}
