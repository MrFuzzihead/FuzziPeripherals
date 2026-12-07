package com.mrfuzzihead.fuzziperipherals.client.selector;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector;

public final class TileItemSelectorRenderer extends TileEntitySpecialRenderer {

    private final RenderItem renderer = new RenderItem() {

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

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        if (!(tile instanceof TileItemSelector)) {
            return;
        }
        TileItemSelector selector = (TileItemSelector) tile;
        int grid = selector.getGridSize();
        if (grid == 0) {
            return;
        }
        double[] centers = grid == 1 ? new double[] { 0.5 }
            : grid == 2 ? new double[] { 0.3, 0.7 } : new double[] { 0.22, 0.5, 0.78 };
        int[] slots = grid == 1 ? new int[] { 0 }
            : grid == 2 ? new int[] { 3, 4, 0, 1 } : new int[] { 6, 7, 8, 3, 4, 5, 0, 1, 2 };
        EntityItem display = new EntityItem(tile.getWorldObj(), 0, 0, 0);
        display.hoverStart = 0.0F;
        renderer.setRenderManager(RenderManager.instance);
        int index = 0;
        for (int row = 0; row < grid; row++) {
            for (int col = 0; col < grid; col++) {
                ItemStack stack = selector.getDisplay(slots[index++]);
                if (stack == null) {
                    continue;
                }
                display.setEntityItemStack(stack);
                GL11.glPushMatrix();
                GL11.glTranslated(x + centers[col], y + 1.01D, z + centers[row]);
                GL11.glRotated(90.0D, 1.0D, 0.0D, 0.0D);
                GL11.glScaled(0.42D, 0.42D, 0.42D);
                RenderItem.renderInFrame = true;
                renderer.doRender(display, 0.0D, 0.0D, 0.0D, 0.0F, 0.0F);
                GL11.glPopMatrix();
            }
        }
        RenderItem.renderInFrame = false;
    }
}
