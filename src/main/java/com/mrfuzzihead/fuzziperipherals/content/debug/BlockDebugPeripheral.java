package com.mrfuzzihead.fuzziperipherals.content.debug;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/**
 * The Phase 1 vertical slice: a block whose peripheral is produced by the adapter engine.
 */
public class BlockDebugPeripheral extends Block implements net.minecraft.block.ITileEntityProvider {

    public BlockDebugPeripheral() {
        super(Material.iron);
        setBlockName("fuzziperipherals.debug_peripheral");
        setBlockTextureName("fuzziperipherals:debug_peripheral");
        setHardness(1.5F);
        setResistance(6.0F);
        setStepSound(Block.soundTypeMetal);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileDebugPeripheral();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }
}
