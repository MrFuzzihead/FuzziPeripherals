package com.mrfuzzihead.fuzziperipherals.content.ae2;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/** The AE2 ME network bridge block. */
public class BlockMEBridge extends Block implements ITileEntityProvider {

    public BlockMEBridge() {
        super(Material.iron);
        setBlockName("fuzziperipherals.me_bridge");
        setBlockTextureName("fuzziperipherals:me_bridge");
        setHardness(2.0F);
        setResistance(8.0F);
        setStepSound(Block.soundTypeMetal);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileMEBridge();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase player, ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, player, stack);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileMEBridge && player instanceof net.minecraft.entity.player.EntityPlayer) {
            ((TileMEBridge) tile).setPlaced((net.minecraft.entity.player.EntityPlayer) player);
        }
    }
}
