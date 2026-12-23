package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.api.rack.TileItemNbt;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockTeleporter extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon frontIcon;

    public BlockTeleporter() {
        super(Material.iron);
        setBlockName("fuzziperipherals.teleporter");
        setHardness(3.0F);
        setResistance(15.0F);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileTeleporter();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase entity, ItemStack stack) {
        int direction = BlockPistonBase.determineOrientation(world, x, y, z, entity);
        world.setBlockMetadataWithNotify(x, y, z, direction, 3);
        // Preserve a detached teleporter snapshot carried by a migrated item (for example an old T2 item).
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileTeleporter) {
            TileItemNbt.apply(stack, tile);
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileTeleporter)) {
            return false;
        }
        ItemStack held = player.getCurrentEquippedItem();
        if (held != null && held.getItem() instanceof ItemTeleporterLinker) {
            return ((ItemTeleporterLinker) held.getItem())
                .useOnTeleporter(held, player, world, (TileTeleporter) tile, x, y, z);
        }
        if (held != null && held.getItem() instanceof ItemTeleporterUpgrade) {
            return ((ItemTeleporterUpgrade) held.getItem()).useOnTeleporter(held, player, world, (TileTeleporter) tile);
        }
        if (!world.isRemote) {
            ((TileTeleporter) tile).sendStatus(player);
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon("fuzziperipherals:teleporter_side");
        frontIcon = register.registerIcon("fuzziperipherals:teleporter_front");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return side == metadata ? frontIcon : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return side == world.getBlockMetadata(x, y, z) ? frontIcon : blockIcon;
    }
}
