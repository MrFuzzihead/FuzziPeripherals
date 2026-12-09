package com.mrfuzzihead.fuzziperipherals.client.turtle;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Simple cube mount model for the Ridable turtle. */
@SideOnly(Side.CLIENT)
public final class ModelRidableTurtle extends ModelBase {

    private final ModelRenderer body;

    public ModelRidableTurtle() {
        textureWidth = 64;
        textureHeight = 32;
        body = new ModelRenderer(this, 0, 0);
        body.addBox(0.0F, 0.0F, 0.0F, 16, 16, 16);
        body.setRotationPoint(0.0F, 0.0F, 0.0F);
        body.setTextureSize(64, 32);
        body.mirror = true;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        super.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        body.render(scale);
    }
}
