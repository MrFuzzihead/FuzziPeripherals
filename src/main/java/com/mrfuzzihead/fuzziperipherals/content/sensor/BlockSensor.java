package com.mrfuzzihead.fuzziperipherals.content.sensor;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/**
 * The placed sensor. The block itself is deliberately plain: all behaviour lives in the tile and adapter.
 */
public class BlockSensor extends Block implements net.minecraft.block.ITileEntityProvider {

    public BlockSensor() {
        super(Material.iron);
        setBlockName("fuzziperipherals.sensor");
        setBlockTextureName("fuzziperipherals:sensor");
        setHardness(1.5F);
        setResistance(6.0F);
        setStepSound(Block.soundTypeMetal);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileSensor();
    }
}
