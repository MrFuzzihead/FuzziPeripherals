package com.mrfuzzihead.fuzziperipherals.content.environment;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/**
 * The environment sensor block. The adapter reads the world; the block itself has no state.
 */
public class BlockEnvironmentSensor extends Block implements net.minecraft.block.ITileEntityProvider {

    public BlockEnvironmentSensor() {
        super(Material.iron);
        setBlockName("fuzziperipherals.environment_sensor");
        setBlockTextureName("fuzziperipherals:environment_sensor");
        setHardness(1.5F);
        setResistance(6.0F);
        setStepSound(Block.soundTypeMetal);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEnvironmentSensor();
    }
}
