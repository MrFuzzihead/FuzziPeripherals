package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.io.IOException;
import java.io.InputStream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Safe atlas availability/binding helper; missing resources fall back to flat rendering. */
@SideOnly(Side.CLIENT)
public final class GlassesUiTextures {

    public static final ResourceLocation ATLAS = new ResourceLocation("fuzziperipherals", GlassesUiTheme.ATLAS_PATH);

    private static volatile Boolean available;

    private GlassesUiTextures() {}

    public static boolean isAvailable(Minecraft minecraft) {
        return isAvailable(minecraft == null ? null : minecraft.getResourceManager());
    }

    static boolean isAvailable(IResourceManager resources) {
        Boolean cached = available;
        if (cached != null) {
            return cached;
        }
        boolean found = resourceExists(resources);
        available = found;
        return found;
    }

    /** Bind the atlas if the resource exists; never leaves an invalid/missing texture bound as usable. */
    public static boolean bind(Minecraft minecraft) {
        if (minecraft == null || !isAvailable(minecraft)) {
            return false;
        }
        return bind(minecraft.getTextureManager());
    }

    static boolean bind(TextureManager textures) {
        if (textures == null || Boolean.FALSE.equals(available)) {
            return false;
        }
        try {
            textures.bindTexture(ATLAS);
            return true;
        } catch (RuntimeException missing) {
            available = Boolean.FALSE;
            return false;
        }
    }

    public static void resetForTest() {
        available = null;
    }

    private static boolean resourceExists(IResourceManager resources) {
        if (resources == null) {
            return false;
        }
        try {
            IResource resource = resources.getResource(ATLAS);
            if (resource == null) {
                return false;
            }
            try (InputStream stream = resource.getInputStream()) {
                return stream != null;
            }
        } catch (IOException | RuntimeException missing) {
            return false;
        }
    }
}
