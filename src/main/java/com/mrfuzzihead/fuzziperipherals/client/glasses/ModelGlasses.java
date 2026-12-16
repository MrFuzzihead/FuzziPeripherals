package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Worn Glasses model and texture adapted from Plethora's MIT-licensed neural interface model. The 22x9 texture and
 * visor/strap geometry are kept together so the thin overlay sits correctly on the player's head.
 */
@SideOnly(Side.CLIENT)
public final class ModelGlasses extends ModelBiped {

    public static final ResourceLocation TEXTURE = new ResourceLocation(
        FuzziPeripherals.MODID,
        "textures/models/glasses.png");

    private static ModelGlasses instance;

    public static ModelGlasses get() {
        if (instance == null) {
            instance = new ModelGlasses();
        }
        return instance;
    }

    private ModelGlasses() {
        textureWidth = 22;
        textureHeight = 9;
        bipedHeadwear = new ModelRenderer(this, 0, 0);

        ModelRenderer main = new ModelRenderer(this, 0, 0);
        main.setRotationPoint(0.0F, 0.0F, 0.0F);
        main.addBox(-0.1F, -5.0F, -5.1F, 5, 3, 1, 0.0F);

        ModelRenderer side = new ModelRenderer(this, 5, 0);
        side.setRotationPoint(0.0F, 0.0F, 0.0F);
        side.addBox(3.9F, -5.0F, -4.1F, 1, 2, 7, 0.0F);

        bipedHeadwear.addChild(main);
        bipedHeadwear.addChild(side);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        GL11.glPushMatrix();
        if (entity != null && entity.isSneaking()) {
            GL11.glTranslatef(0.0F, 0.2F, 0.0F);
        }
        bipedHeadwear.render(scale);
        GL11.glPopMatrix();
    }
}
