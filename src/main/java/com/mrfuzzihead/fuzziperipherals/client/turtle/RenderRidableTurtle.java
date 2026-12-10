package com.mrfuzzihead.fuzziperipherals.client.turtle;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dan200.computercraft.client.render.ModelTurtle;

/** Renders the Ridable turtle mount using ComputerCraft's turtle model. */
@SideOnly(Side.CLIENT)
public final class RenderRidableTurtle extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("computercraft", "textures/models/turtle.png");

    private final ModelTurtle model = new ModelTurtle();

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        bindEntityTexture(entity);
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glTranslated(x - 0.5D, y, z - 0.5D);
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        GL11.glRotatef(entity.rotationYaw, 0.0F, -1.0F, 0.0F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        model.render(0.0625F);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
