package com.mrfuzzihead.fuzziperipherals.content.rack;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.client.rack.GuiPeripheralRack;

import cpw.mods.fml.common.network.IGuiHandler;

/** GUI wiring for the peripheral rack. */
public final class PeripheralRackGuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TilePeripheralRack
            ? new ContainerPeripheralRack(player.inventory, (TilePeripheralRack) tile)
            : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TilePeripheralRack ? new GuiPeripheralRack(player, (TilePeripheralRack) tile) : null;
    }
}
