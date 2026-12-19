package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.api.rack.TileItemNbt;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockPlayerInterface extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockPlayerInterface() {
        super(Material.iron);
        setBlockName("fuzziperipherals.player_interface");
        setHardness(2.0F);
        setResistance(8.0F);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new PlayerInterfaceTile();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, net.minecraft.entity.EntityLivingBase placer,
        ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, placer, stack);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof PlayerInterfaceTile) {
            TileItemNbt.apply(stack, tile);
        }
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        ItemStack drop = null;
        if (world != null && !world.isRemote && willHarvest && !world.restoringBlockSnapshots) {
            Item item = Item.getItemFromBlock(this);
            if (item != null) {
                drop = new ItemStack(item, 1, 0);
                TileEntity tile = world.getTileEntity(x, y, z);
                if (tile instanceof PlayerInterfaceTile && ((PlayerInterfaceTile) tile).hasStoredState()) {
                    TileItemNbt.write(drop, tile);
                }
            }
        }
        boolean removed = super.removedByPlayer(world, player, x, y, z, willHarvest);
        if (removed && drop != null) {
            dropBlockAsItem(world, x, y, z, drop);
        }
        return removed;
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        // The NBT-bearing item drop is emitted by removedByPlayer before the tile is removed.
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(FuzziPeripherals.instance, PlayerInterfaceGuiHandler.GUI_INTERFACE, world, x, y, z);
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("fuzziperipherals:player_interface");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return icon;
    }
}
