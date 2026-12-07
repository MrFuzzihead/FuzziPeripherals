package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.IGuiHandler;

public final class ItemSelectorGuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != BlockItemSelector.GUI_ID) {
            return null;
        }
        Object tile = world.getTileEntity(x, y, z);
        return tile instanceof TileItemSelector ? new ContainerItemSelector(player.inventory, (TileItemSelector) tile)
            : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        Object tile = world.getTileEntity(x, y, z);
        return id == BlockItemSelector.GUI_ID && tile instanceof TileItemSelector
            ? new com.mrfuzzihead.fuzziperipherals.client.selector.GuiItemSelector(
                new ContainerItemSelector(player.inventory, (TileItemSelector) tile))
            : null;
    }
}
