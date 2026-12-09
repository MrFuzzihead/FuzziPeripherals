package com.mrfuzzihead.fuzziperipherals.client.turtle;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Renders the Ridable turtle mount as a compact shell block. */
@SideOnly(Side.CLIENT)
public final class RenderRidableTurtle extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "fuzziperipherals:textures/models/ridable_turtle.png");

    private final ModelBase model = new ModelRidableTurtle();

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        bindEntityTexture(entity);
        GL11.glPushMatrix();
        GL11.glTranslated(x - 0.5D, y, z - 0.5D);
        model.render(entity, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
