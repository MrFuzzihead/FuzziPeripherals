package com.mrfuzzihead.fuzziperipherals.content.rack;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.api.rack.TileItemNbt;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/** Block that stores and exposes peripheral modules through a GUI and Lua wrapper. */
public final class BlockPeripheralRack extends BlockContainer {

    public static final int GUI_ID = 0;

    public BlockPeripheralRack() {
        super(Material.iron);
        setBlockName("fuzziperipherals.peripheral_rack");
        setBlockTextureName("fuzziperipherals:player_interface");
        setHardness(2.0F);
        setResistance(8.0F);
        setStepSound(Block.soundTypeMetal);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TilePeripheralRack();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(FuzziPeripherals.instance, GUI_ID, world, x, y, z);
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, placer, stack);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TilePeripheralRack) {
            TileItemNbt.apply(stack, tile);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int metadata) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TilePeripheralRack) {
            List<ItemStack> drops = ((TilePeripheralRack) tile).dropContents();
            for (ItemStack drop : drops) {
                if (drop != null) {
                    world.spawnEntityInWorld(new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, drop.copy()));
                }
            }
        }
        super.breakBlock(world, x, y, z, block, metadata);
    }
}
