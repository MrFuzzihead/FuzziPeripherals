package com.mrfuzzihead.fuzziperipherals.content.ticket;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Railcraft routing-ticket machine block. */
public final class BlockTicketMachine extends BlockContainer {

    public static final int GUI_ID = 0;

    @SideOnly(Side.CLIENT)
    private IIcon iconEmpty;

    @SideOnly(Side.CLIENT)
    private IIcon iconFull;

    public BlockTicketMachine() {
        super(Material.iron);
        setBlockName("fuzziperipherals.ticket_machine");
        setHardness(2.5F);
        setResistance(10.0F);
        setStepSound(Block.soundTypeMetal);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileTicketMachine();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister registry) {
        iconEmpty = registry.registerIcon("fuzziperipherals:ticket_machine");
        iconFull = registry.registerIcon("fuzziperipherals:ticket_machine_full");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return (metadata & 1) == 1 ? iconFull : iconEmpty;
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
        if (tile instanceof TileTicketMachine && placer instanceof EntityPlayer) {
            ((TileTicketMachine) tile).setOwner((EntityPlayer) placer);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int metadata) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileTicketMachine) {
            List<ItemStack> drops = ((TileTicketMachine) tile).dropContents();
            for (ItemStack drop : drops) {
                if (drop != null) {
                    world.spawnEntityInWorld(new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, drop.copy()));
                }
            }
        }
        super.breakBlock(world, x, y, z, block, metadata);
    }
}
