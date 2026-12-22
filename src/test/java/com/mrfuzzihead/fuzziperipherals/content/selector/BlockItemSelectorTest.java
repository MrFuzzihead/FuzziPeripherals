package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

class BlockItemSelectorTest {

    @Test
    void constructorAndMetadataDelegationMatchContract() {
        BlockItemSelector block = new BlockItemSelector();
        assertEquals(Material.ground, block.getMaterial());
        assertEquals(1.0F, block.getBlockHardness(null, 0, 0, 0), 0.0F);
        assertEquals("tile.fuzziperipherals.item_selector", block.getUnlocalizedName());
        assertTrue(block instanceof net.minecraft.block.ITileEntityProvider);
        assertEquals(
            TileItemSelector.class,
            block.createNewTileEntity(null, 0)
                .getClass());

        int oldRenderId = BlockItemSelector.renderId;
        try {
            BlockItemSelector.renderId = 432;
            assertEquals(432, block.getRenderType());
        } finally {
            BlockItemSelector.renderId = oldRenderId;
        }
        assertEquals(6, block.getValidRotations(null, 0, 0, 0).length);
    }

    @Test
    void surfaceAndEntityPlacementUseSharedOrientationRules() {
        BlockItemSelector block = new BlockItemSelector();
        World world = mock(World.class);
        for (int side = 0; side < 6; side++) {
            assertEquals(
                SelectorOrientation.fromSurface(ForgeDirection.getOrientation(side))
                    .ordinal(),
                block.onBlockPlaced(world, 1, 2, 3, side, 0.0F, 0.0F, 0.0F, 0));
        }
        assertEquals(0, block.onBlockPlaced(world, 1, 2, 3, 99, 0.0F, 0.0F, 0.0F, 0));

        EntityLivingBase placer = mock(EntityLivingBase.class);
        placer.rotationYaw = 90.0F;
        placer.rotationPitch = 0.0F;
        when(world.getBlockMetadata(1, 2, 3)).thenReturn(99);
        block.onBlockPlacedBy(world, 1, 2, 3, placer, null);
        verify(world).setBlockMetadataWithNotify(1, 2, 3, SelectorOrientation.EAST_DOWN.ordinal(), 3);

        clearInvocations(world);
        when(world.getBlockMetadata(1, 2, 3)).thenReturn(SelectorOrientation.EAST_DOWN.ordinal());
        block.onBlockPlacedBy(world, 1, 2, 3, placer, null);
        verify(world, never()).setBlockMetadataWithNotify(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());

        World remoteWorld = mock(World.class);
        remoteWorld.isRemote = true;
        block.onBlockPlacedBy(remoteWorld, 1, 2, 3, placer, null);
        verify(remoteWorld, never()).getBlockMetadata(1, 2, 3);
        block.onBlockPlacedBy(null, 1, 2, 3, placer, null);
        World localWorld = mock(World.class);
        block.onBlockPlacedBy(localWorld, 1, 2, 3, null, null);
        verify(localWorld, never()).getBlockMetadata(1, 2, 3);
    }

    @Test
    void rotateBlockCyclesOrientationsAndRejectsNoOps() {
        BlockItemSelector block = new BlockItemSelector();
        World world = mock(World.class);
        when(world.getBlockMetadata(1, 2, 3)).thenReturn(SelectorOrientation.NORTH_DOWN.ordinal());
        assertTrue(block.rotateBlock(world, 1, 2, 3, ForgeDirection.EAST));
        verify(world).setBlockMetadataWithNotify(1, 2, 3, SelectorOrientation.EAST_DOWN.ordinal(), 3);

        when(world.getBlockMetadata(1, 2, 3)).thenReturn(SelectorOrientation.EAST_DOWN.ordinal());
        assertFalse(block.rotateBlock(world, 1, 2, 3, ForgeDirection.EAST));
        assertFalse(block.rotateBlock(world, 1, 2, 3, ForgeDirection.UNKNOWN));
        assertFalse(block.rotateBlock(world, 1, 2, 3, null));
        assertFalse(block.rotateBlock(null, 1, 2, 3, ForgeDirection.EAST));
    }

    @Test
    void blockActivationHandlesClientSneakEmptySlotAndOpening() {
        BlockItemSelector block = new BlockItemSelector();
        World world = mock(World.class);
        EntityPlayer player = mock(EntityPlayer.class);
        TileItemSelector selector = mock(TileItemSelector.class);

        assertFalse(block.onBlockActivated(world, 1, 2, 3, player, 2, 0.5F, 0.5F, 0.5F));
        verify(world).getTileEntity(1, 2, 3);

        when(world.getTileEntity(1, 2, 3)).thenReturn(selector);
        world.isRemote = true;
        assertTrue(block.onBlockActivated(world, 1, 2, 3, null, 2, 0.5F, 0.5F, 0.5F));
        world.isRemote = false;

        assertFalse(block.onBlockActivated(world, 1, 2, 3, null, 2, 0.5F, 0.5F, 0.5F));

        when(player.isSneaking()).thenReturn(true);
        assertTrue(block.onBlockActivated(world, 1, 2, 3, player, 2, 0.5F, 0.5F, 0.5F));
        verify(player, never()).openGui(any(), anyInt(), eq(world), eq(1), eq(2), eq(3));
        when(player.isSneaking()).thenReturn(false);

        when(world.getBlockMetadata(1, 2, 3)).thenReturn(SelectorOrientation.UP_SOUTH.ordinal());
        when(selector.getClickedSlot(eq(SelectorOrientation.UP_SOUTH), eq(0.5D), eq(1.0D), eq(0.5D))).thenReturn(4);
        when(selector.getDisplay(4)).thenReturn(TestSelectorItems.stack(TestSelectorItems.STONE));
        assertTrue(block.onBlockActivated(world, 1, 2, 3, player, 1, 0.5F, 1.0F, 0.5F));
        verify(selector).fireSlotClick(4);
        verify(player, never()).openGui(any(), anyInt(), eq(world), eq(1), eq(2), eq(3));

        when(
            selector.getClickedSlot(
                eq(SelectorOrientation.UP_SOUTH),
                eq((double) 0.33F),
                eq((double) 1.0F),
                eq((double) 0.33F))).thenReturn(0);
        when(selector.getDisplay(0)).thenReturn(null);
        assertTrue(block.onBlockActivated(world, 1, 2, 3, player, 1, 0.33F, 1.0F, 0.33F));
        verify(selector, never()).fireSlotClick(0);

        when(
            selector.getClickedSlot(
                eq(SelectorOrientation.UP_SOUTH),
                eq((double) 0.1F),
                eq((double) 1.0F),
                eq((double) 0.1F))).thenReturn(-1);
        assertTrue(block.onBlockActivated(world, 1, 2, 3, player, 1, 0.1F, 1.0F, 0.1F));
        ArgumentCaptor<Object> mod = ArgumentCaptor.forClass(Object.class);
        verify(player).openGui(mod.capture(), eq(BlockItemSelector.GUI_ID), eq(world), eq(1), eq(2), eq(3));
        assertSame(FuzziPeripherals.instance, mod.getValue());
    }

    @Test
    void iconsMapLocalFacesForEveryOrientationAndInventory() {
        BlockItemSelector block = new BlockItemSelector();
        IIconRegister register = mock(IIconRegister.class);
        IIcon front = mock(IIcon.class);
        IIcon side = mock(IIcon.class);
        IIcon bottom = mock(IIcon.class);
        when(register.registerIcon("fuzziperipherals:item_selector")).thenReturn(front);
        when(register.registerIcon("fuzziperipherals:item_selector_side")).thenReturn(side);
        when(register.registerIcon("fuzziperipherals:item_selector_bottom")).thenReturn(bottom);
        block.registerBlockIcons(register);
        verify(register).registerIcon("fuzziperipherals:item_selector");
        verify(register).registerIcon("fuzziperipherals:item_selector_side");
        verify(register).registerIcon("fuzziperipherals:item_selector_bottom");

        for (SelectorOrientation orientation : SelectorOrientation.values()) {
            for (int sideIndex = 0; sideIndex < 6; sideIndex++) {
                ForgeDirection local = orientation.worldToLocalSide(ForgeDirection.getOrientation(sideIndex));
                IIcon expected = local == ForgeDirection.UP ? front : local == ForgeDirection.DOWN ? bottom : side;
                assertSame(
                    expected,
                    block.getIcon(sideIndex, orientation.ordinal()),
                    orientation + " side " + sideIndex);

                IBlockAccess world = mock(IBlockAccess.class);
                when(world.getBlockMetadata(4, 5, 6)).thenReturn(orientation.ordinal());
                assertSame(expected, block.getIcon(world, 4, 5, 6, sideIndex));
            }
        }
        ForgeDirection fallbackLocal = SelectorOrientation.fromMetadata(99)
            .worldToLocalSide(ForgeDirection.UP);
        IIcon fallbackIcon = fallbackLocal == ForgeDirection.UP ? front
            : fallbackLocal == ForgeDirection.DOWN ? bottom : side;
        assertSame(fallbackIcon, block.getIcon(1, 99), "invalid metadata falls back to orientation zero");

        for (int sideIndex = 0; sideIndex < 6; sideIndex++) {
            ForgeDirection local = SelectorOrientation.INVENTORY
                .worldToLocalSide(ForgeDirection.getOrientation(sideIndex));
            IIcon expected = local == ForgeDirection.UP ? front : local == ForgeDirection.DOWN ? bottom : side;
            assertSame(expected, block.getInventoryIcon(sideIndex));
        }
    }

    @Test
    void selectionCacheUsesSlotBoxAndFallsBackToFullBlock() {
        BlockItemSelector block = new BlockItemSelector();
        World world = mock(World.class);
        TileItemSelector tile = new TileItemSelector();
        tile.xCoord = 10;
        tile.yCoord = 20;
        tile.zCoord = 30;
        tile.setDisplay(4, TestSelectorItems.stack(TestSelectorItems.STONE));
        tile.setDisplay(8, TestSelectorItems.stack(TestSelectorItems.STONE));
        when(world.getTileEntity(10, 20, 30)).thenReturn(tile);
        when(world.getBlockMetadata(10, 20, 30)).thenReturn(SelectorOrientation.NORTH_DOWN.ordinal());

        MovingObjectPosition target = new MovingObjectPosition(
            10,
            20,
            30,
            2,
            Vec3.createVectorHelper(10.5D, 20.5D, 30.0D));
        block.updateSelection(world, 10, 20, 30, target);
        AxisAlignedBB selected = block.getSelectedBoundingBoxFromPool(world, 10, 20, 30);
        assertEquals(10.5D - 0.085D, selected.minX, 1e-9D);
        assertEquals(10.5D + 0.085D, selected.maxX, 1e-9D);
        assertEquals(30.0D - 0.085D, selected.minZ, 1e-9D);
        assertEquals(30.0D + 0.085D, selected.maxZ, 1e-9D);

        AxisAlignedBB otherCoords = block.getSelectedBoundingBoxFromPool(world, 11, 20, 30);
        assertEquals(11.0D, otherCoords.minX, 0.0D);
        assertEquals(12.0D, otherCoords.maxX, 0.0D);

        block.updateSelection(world, 10, 20, 30, null);
        AxisAlignedBB fallback = block.getSelectedBoundingBoxFromPool(world, 10, 20, 30);
        assertEquals(10.0D, fallback.minX, 0.0D);
        assertEquals(11.0D, fallback.maxX, 0.0D);

        MovingObjectPosition outside = new MovingObjectPosition(
            10,
            20,
            30,
            2,
            Vec3.createVectorHelper(10.5D, 20.5D, 29.0D));
        block.updateSelection(world, 10, 20, 30, outside);
        assertEquals(10.0D, block.getSelectedBoundingBoxFromPool(world, 10, 20, 30).minX, 0.0D);

        block.updateSelection(null, 10, 20, 30, target);
        when(world.getTileEntity(10, 20, 30)).thenReturn(null);
        block.updateSelection(world, 10, 20, 30, target);
        assertEquals(10.0D, block.getSelectedBoundingBoxFromPool(world, 10, 20, 30).minX, 0.0D);
    }
}
