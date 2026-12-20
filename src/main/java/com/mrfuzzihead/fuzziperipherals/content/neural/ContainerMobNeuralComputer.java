package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

import dan200.computercraft.shared.computer.inventory.IContainerComputer;

/** Slotless connector-backed terminal container for an active mob neural host. */
public final class ContainerMobNeuralComputer extends Container implements IContainerComputer {

    private final int instanceId;
    private final int computerId;
    private final int entityId;

    public ContainerMobNeuralComputer(EntityPlayer player, int instanceId, int computerId, int entityId) {
        this.instanceId = instanceId;
        this.computerId = computerId;
        this.entityId = entityId;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        if (player != null && player.worldObj != null && player.worldObj.isRemote) {
            return true;
        }
        return NeuralMobTerminalService.canUseContainer(player, instanceId, computerId, entityId);
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        NeuralMobTerminalService.closeSession(player);
    }

    @Override
    public int getInstanceID() {
        return instanceId;
    }

    public int getComputerId() {
        return computerId;
    }

    public int getEntityId() {
        return entityId;
    }
}
