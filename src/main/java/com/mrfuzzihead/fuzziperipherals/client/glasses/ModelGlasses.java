package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Worn Glasses model using OpenPeripheral Addons' MIT-licensed glasses armor texture layout. The 128x64 PNG is a
 * 2x-resolution version of Minecraft's standard 64x32 biped armor UV map, so the stock head box maps the artwork when
 * {@link ModelBiped} keeps its default 64x32 texture dimensions. The 1.0F expansion matches the outer helmet pass
 * used by {@code RenderPlayer} for OPA's default armor model.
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
        super(1.0F);
        textureWidth = 64;
        textureHeight = 32;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        bipedHead.render(scale);
    }
}
