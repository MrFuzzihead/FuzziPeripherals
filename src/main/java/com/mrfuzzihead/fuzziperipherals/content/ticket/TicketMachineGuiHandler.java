package com.mrfuzzihead.fuzziperipherals.content.ticket;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.client.ticket.GuiTicketMachine;

import cpw.mods.fml.common.network.IGuiHandler;

/** GUI wiring for the ticket machine. */
public final class TicketMachineGuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileTicketMachine
            ? new ContainerTicketMachine(player.inventory, (TileTicketMachine) tile)
            : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileTicketMachine ? new GuiTicketMachine(player, (TileTicketMachine) tile) : null;
    }
}
