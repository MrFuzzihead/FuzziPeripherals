package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.client.player.GuiPlayerInterface;

import cpw.mods.fml.common.network.IGuiHandler;

public class PlayerInterfaceGuiHandler implements IGuiHandler {

    public static final int GUI_INTERFACE = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != GUI_INTERFACE) {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof PlayerInterfaceTile ? new ContainerPlayerInterface(player, (PlayerInterfaceTile) tile)
            : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != GUI_INTERFACE) {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof PlayerInterfaceTile ? new GuiPlayerInterface(player, (PlayerInterfaceTile) tile) : null;
    }
}
