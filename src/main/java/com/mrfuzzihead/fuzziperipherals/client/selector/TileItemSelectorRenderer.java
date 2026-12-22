package com.mrfuzzihead.fuzziperipherals.client.selector;

import java.nio.FloatBuffer;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.selector.SelectorLayout;
import com.mrfuzzihead.fuzziperipherals.content.selector.SelectorOrientation;
import com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector;

public final class TileItemSelectorRenderer extends TileEntitySpecialRenderer {

    private RenderItem renderer;
    private final Map<SelectorOrientation, FloatBuffer> orientationMatrices = new EnumMap<>(SelectorOrientation.class);
    private EntityItem displayEntity;

    private RenderItem renderer() {
        if (renderer == null) {
            renderer = new RenderItem() {

                @Override
                public boolean shouldSpreadItems() {
                    return false;
                }

                @Override
                public boolean shouldBob() {
                    return false;
                }

                @Override
                public byte getMiniBlockCount(ItemStack stack, byte original) {
                    return 1;
                }

                @Override
                public byte getMiniItemCount(ItemStack stack, byte original) {
                    return 1;
                }
            };
        }
        return renderer;
    }

    private FloatBuffer matrixFor(SelectorOrientation orientation) {
        FloatBuffer buffer = orientationMatrices.get(orientation);
        if (buffer == null) {
            buffer = BufferUtils.createFloatBuffer(16);
            buffer.put(orientation.glMatrix());
            buffer.flip();
            orientationMatrices.put(orientation, buffer);
        }
        return buffer;
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        if (!Config.itemSelectorEnabled || !(tile instanceof TileItemSelector)) {
            return;
        }
        TileItemSelector selector = (TileItemSelector) tile;
        int gridSize = selector.getGridSize();
        if (gridSize == 0) {
            return;
        }
        SelectorOrientation orientation = resolveOrientation(selector);
        FloatBuffer matrix = matrixFor(orientation);
        RenderItem itemRenderer = renderer();
        itemRenderer.setRenderManager(RenderManager.instance);
        EntityItem display = getDisplayEntity(selector);

        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
            matrix.rewind();
            GL11.glMultMatrix(matrix);
            for (SelectorLayout.SlotInfo slot : SelectorLayout.slots(gridSize)) {
                ItemStack stack = selector.getDisplay(slot.slot);
                if (stack == null) {
                    continue;
                }
                GL11.glPushMatrix();
                try {
                    // Local centered coordinates: block corner x/z become -0.5..+0.5, local +Y is the front face.
                    GL11.glTranslated(slot.x - 0.5D, 0.501D, slot.z - 0.5D + 0.03D);
                    GL11.glRotated(-90.0D, 1.0D, 0.0D, 0.0D);
                    double scale = slot.renderScale();
                    GL11.glScaled(scale, scale, scale);
                    display.setEntityItemStack(stack);
                    runRenderInFrame(() -> itemRenderer.doRender(display, 0.0D, 0.0D, 0.0D, 0.0F, 0.0F));
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            GL11.glPopMatrix();
        }
    }

    /** Run a render action with the flat-item flag set and restore the previous value even on failure. */
    static void runRenderInFrame(Runnable action) {
        boolean previous = RenderItem.renderInFrame;
        RenderItem.renderInFrame = true;
        try {
            action.run();
        } finally {
            RenderItem.renderInFrame = previous;
        }
    }

    static SelectorOrientation resolveOrientation(TileItemSelector selector) {
        World world = selector.getWorldObj();
        if (world != null) {
            return SelectorOrientation
                .fromMetadata(world.getBlockMetadata(selector.xCoord, selector.yCoord, selector.zCoord));
        }
        return SelectorOrientation.fromMetadata(selector.blockMetadata);
    }

    /** Cached display entity, reused across frames and tile updates instead of allocating per item per frame. */
    EntityItem getDisplayEntity(TileItemSelector selector) {
        World world = selector.getWorldObj();
        if (displayEntity == null || displayEntity.worldObj != world) {
            displayEntity = new EntityItem(world, 0.0D, 0.0D, 0.0D);
            displayEntity.hoverStart = 0.0F;
        }
        return displayEntity;
    }
}
