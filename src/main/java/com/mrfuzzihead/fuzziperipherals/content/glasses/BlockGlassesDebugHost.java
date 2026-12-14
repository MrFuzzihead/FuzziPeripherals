package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

/** Hidden W0 host. No recipe, no creative-tab entry; use only for development and tests. */
public class BlockGlassesDebugHost extends BlockContainer {

    public BlockGlassesDebugHost() {
        super(Material.iron);
        setBlockName("fuzziperipherals.glasses_debug_host");
        setBlockTextureName("fuzziperipherals:debug_peripheral");
        setHardness(1.5F);
        setResistance(6.0F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileGlassesDebugHost();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem();
        if (held == null || !(held.getItem() instanceof ItemGlasses)) {
            return false;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileGlassesDebugHost)) {
            return false;
        }
        long terminalId = ((TileGlassesDebugHost) tile).getOrCreateTerminalId();
        ((ItemGlasses) held.getItem()).bindToDebugHost(held, terminalId);
        player.addChatMessage(
            new ChatComponentText(
                "Glasses bound to terminal "
                    + com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId.format(terminalId)));
        return true;
    }
}
