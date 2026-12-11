package com.mrfuzzihead.fuzziperipherals.content.pocket;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import dan200.computercraft.api.peripheral.IComputerAccess;

class PocketMotionPeripheralTest {

    private PocketMotionPeripheral peripheral;
    private IComputerAccess computer;

    @AfterEach
    void detach() {
        if (peripheral != null && computer != null) {
            peripheral.detach(computer);
        }
    }

    @Test
    void emitsLocationAndRotationChanges() {
        World world = mock(World.class);
        world.isRemote = false;
        EntityPlayer player = mock(EntityPlayer.class);
        player.worldObj = world;
        player.posX = 1.0D;
        player.posY = 2.0D;
        player.posZ = 3.0D;
        player.rotationYaw = 10.0F;
        player.rotationPitch = 20.0F;

        computer = mock(IComputerAccess.class);
        peripheral = new PocketMotionPeripheral();
        peripheral.attach(computer);
        peripheral.update(player);

        player.posX = 2.0D;
        player.rotationYaw = 30.0F;
        peripheral.update(player);

        verify(computer).queueEvent(eq("locationChanged"), any(Object[].class));
        verify(computer).queueEvent(eq("rotationChanged"), any(Object[].class));
    }
}
