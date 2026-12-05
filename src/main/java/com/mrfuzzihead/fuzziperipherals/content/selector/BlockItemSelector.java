package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

public class BlockItemSelector extends Block implements net.minecraft.block.ITileEntityProvider {

    public static final int GUI_ID = 0;

    public BlockItemSelector() {
        super(Material.iron);
        setBlockName("fuzziperipherals.item_selector");
        setBlockTextureName("fuzziperipherals:item_selector");
        setHardness(1.5F);
        setResistance(6.0F);
        setStepSound(Block.soundTypeMetal);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileItemSelector();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileItemSelector)) {
            return false;
        }
        TileItemSelector selector = (TileItemSelector) tile;
        int slot = selector.getClickedSlot(side, hitX, hitY, hitZ);
        if (slot >= 0) {
            if (!world.isRemote) {
                selector.fireSlotClick(slot);
            }
            return true;
        }
        if (!world.isRemote) {
            player.openGui(FuzziPeripherals.instance, GUI_ID, world, x, y, z);
        }
        return true;
    }
}
