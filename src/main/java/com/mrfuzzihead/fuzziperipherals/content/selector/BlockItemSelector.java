package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockItemSelector extends Block implements ITileEntityProvider {

    public static final int GUI_ID = 0;

    /** Render id assigned by the client proxy when the selector is enabled. */
    public static int renderId = 0;

    private IIcon frontIcon;
    private IIcon sideIcon;
    private IIcon bottomIcon;

    // Client-only cache used by the block highlight pass.
    private AxisAlignedBB selectionBox;
    private int selectionX = Integer.MIN_VALUE;
    private int selectionY = Integer.MIN_VALUE;
    private int selectionZ = Integer.MIN_VALUE;

    public BlockItemSelector() {
        super(Material.ground);
        setBlockName("fuzziperipherals.item_selector");
        setBlockTextureName("fuzziperipherals:item_selector");
        setHardness(1.0F);
        setStepSound(Block.soundTypeStone);
        setCreativeTab(com.mrfuzzihead.fuzziperipherals.content.ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileItemSelector();
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ,
        int metadata) {
        return SelectorOrientation.fromSurface(ForgeDirection.getOrientation(side))
            .ordinal();
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, placer, stack);
        if (world == null || world.isRemote || placer == null) {
            return;
        }
        int orientation = SelectorOrientation.fromEntity(placer)
            .ordinal();
        if (world.getBlockMetadata(x, y, z) != orientation) {
            world.setBlockMetadataWithNotify(x, y, z, orientation, 3);
        }
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        if (world == null || axis == null) {
            return false;
        }
        SelectorOrientation current = SelectorOrientation.fromMetadata(world.getBlockMetadata(x, y, z));
        SelectorOrientation rotated = current.rotateWithTool(axis);
        if (rotated == null || rotated == current) {
            return false;
        }
        world.setBlockMetadataWithNotify(x, y, z, rotated.ordinal(), 3);
        return true;
    }

    @Override
    public ForgeDirection[] getValidRotations(World world, int x, int y, int z) {
        return ForgeDirection.VALID_DIRECTIONS;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileItemSelector)) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        if (player == null) {
            return false;
        }
        if (player.isSneaking()) {
            return true;
        }
        TileItemSelector selector = (TileItemSelector) tile;
        SelectorOrientation orientation = SelectorOrientation.fromMetadata(world.getBlockMetadata(x, y, z));
        int slot = selector.getClickedSlot(orientation, hitX, hitY, hitZ);
        if (slot >= 0) {
            if (selector.getDisplay(slot) != null) {
                selector.fireSlotClick(slot);
            }
            return true;
        }
        player.openGui(FuzziPeripherals.instance, GUI_ID, world, x, y, z);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister registry) {
        frontIcon = registry.registerIcon("fuzziperipherals:item_selector");
        sideIcon = registry.registerIcon("fuzziperipherals:item_selector_side");
        bottomIcon = registry.registerIcon("fuzziperipherals:item_selector_bottom");
        blockIcon = frontIcon;
    }

    /**
     * Metadata-based icon lookup used for block particles and generic block-item fallbacks. The inventory renderer
     * explicitly requests {@link SelectorOrientation#INVENTORY_METADATA}.
     */
    @Override
    public IIcon getIcon(int side, int metadata) {
        SelectorOrientation orientation = SelectorOrientation.fromMetadata(metadata);
        return iconForLocal(orientation.worldToLocalSide(ForgeDirection.getOrientation(side)));
    }

    @Override
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return getIcon(side, world.getBlockMetadata(x, y, z));
    }

    /** Icon for the fixed inventory preview orientation. */
    public IIcon getInventoryIcon(int side) {
        return getIcon(side, SelectorOrientation.INVENTORY_METADATA);
    }

    private IIcon iconForLocal(ForgeDirection localSide) {
        if (localSide == ForgeDirection.UP) {
            return frontIcon;
        }
        if (localSide == ForgeDirection.DOWN) {
            return bottomIcon;
        }
        return sideIcon;
    }

    /**
     * Update the client selection box cache from the current block highlight target. Called by the client highlight
     * handler before vanilla queries {@link #getSelectedBoundingBoxFromPool}.
     */
    @SideOnly(Side.CLIENT)
    public void updateSelection(World world, int x, int y, int z, MovingObjectPosition target) {
        if (world == null || target == null) {
            selectionBox = null;
            return;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileItemSelector)) {
            selectionBox = null;
            return;
        }
        SelectorOrientation orientation = SelectorOrientation.fromMetadata(world.getBlockMetadata(x, y, z));
        AxisAlignedBB box = ((TileItemSelector) tile).getSelection(orientation, target.hitVec);
        if (box == null) {
            selectionBox = null;
            return;
        }
        selectionBox = box;
        selectionX = x;
        selectionY = y;
        selectionZ = z;
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        if (selectionBox != null && selectionX == x && selectionY == y && selectionZ == z) {
            return selectionBox;
        }
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }
}
