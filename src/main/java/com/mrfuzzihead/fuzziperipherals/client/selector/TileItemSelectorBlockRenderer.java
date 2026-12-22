package com.mrfuzzihead.fuzziperipherals.client.selector;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.content.selector.BlockItemSelector;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * Renders the selector cube with orientation-mapped face icons. The world cube is a full block, so the standard
 * renderer is used for correct lighting and ambient occlusion; only the fixed inventory preview needs a manual cube.
 */
public final class TileItemSelectorBlockRenderer implements ISimpleBlockRenderingHandler {

    private final int renderId;

    public TileItemSelectorBlockRenderer(int renderId) {
        this.renderId = renderId;
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        block.setBlockBoundsForItemRender();
        renderer.setRenderBoundsFromBlock(block);
        IIcon[] icons = new IIcon[6];
        if (block instanceof BlockItemSelector) {
            for (int side = 0; side < 6; side++) {
                icons[side] = ((BlockItemSelector) block).getInventoryIcon(side);
            }
        } else {
            for (int side = 0; side < 6; side++) {
                icons[side] = block.getIcon(side, metadata);
            }
        }

        GL11.glPushMatrix();
        try {
            GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
            renderFace(renderer, block, 0, icons[0]);
            renderFace(renderer, block, 1, icons[1]);
            renderFace(renderer, block, 2, icons[2]);
            renderFace(renderer, block, 3, icons[3]);
            renderFace(renderer, block, 4, icons[4]);
            renderFace(renderer, block, 5, icons[5]);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void renderFace(RenderBlocks renderer, Block block, int side, IIcon icon) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        switch (side) {
            case 0:
                tessellator.setNormal(0.0F, -1.0F, 0.0F);
                renderer.renderFaceYNeg(block, 0.0D, 0.0D, 0.0D, icon);
                break;
            case 1:
                tessellator.setNormal(0.0F, 1.0F, 0.0F);
                renderer.renderFaceYPos(block, 0.0D, 0.0D, 0.0D, icon);
                break;
            case 2:
                tessellator.setNormal(0.0F, 0.0F, -1.0F);
                renderer.renderFaceZNeg(block, 0.0D, 0.0D, 0.0D, icon);
                break;
            case 3:
                tessellator.setNormal(0.0F, 0.0F, 1.0F);
                renderer.renderFaceZPos(block, 0.0D, 0.0D, 0.0D, icon);
                break;
            case 4:
                tessellator.setNormal(-1.0F, 0.0F, 0.0F);
                renderer.renderFaceXNeg(block, 0.0D, 0.0D, 0.0D, icon);
                break;
            case 5:
                tessellator.setNormal(1.0F, 0.0F, 0.0F);
                renderer.renderFaceXPos(block, 0.0D, 0.0D, 0.0D, icon);
                break;
            default:
                break;
        }
        tessellator.draw();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        return renderer.renderStandardBlock(block, x, y, z);
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return renderId;
    }
}
