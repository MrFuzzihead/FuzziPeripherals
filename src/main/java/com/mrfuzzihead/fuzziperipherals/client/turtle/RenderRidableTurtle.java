package com.mrfuzzihead.fuzziperipherals.client.turtle;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The placed turtle block is the visible turtle. The mount entity is only the
 * interaction/rider anchor, so it must not draw a second turtle model at the same
 * position.
 */
@SideOnly(Side.CLIENT)
public final class RenderRidableTurtle extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("computercraft", "textures/models/turtle.png");

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {}

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
