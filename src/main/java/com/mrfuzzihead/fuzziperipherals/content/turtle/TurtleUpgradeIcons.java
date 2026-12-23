package com.mrfuzzihead.fuzziperipherals.content.turtle;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Block-atlas icons for peripheral turtle upgrades.
 *
 * <p>
 * ComputerCraft's peripheral-upgrade renderer binds texture map 0 (the blocks atlas) before sampling the upgrade
 * icon. Vanilla item icons live on texture map 1 (the items atlas), so returning an item {@code IIcon} renders with
 * invalid UVs. These small block-atlas sprites keep the vanilla item silhouettes used by the six peripheral turtle
 * upgrades while matching ComputerCraft's renderer.
 */
public final class TurtleUpgradeIcons {

    public static final String FEEDER = "fuzziperipherals:turtle/feeder";
    public static final String GARDENER = "fuzziperipherals:turtle/gardener";
    public static final String CHUNK_LOADER = "fuzziperipherals:turtle/chunk_loader";
    public static final String COMPASS = "fuzziperipherals:turtle/compass";
    public static final String SIGN_READER = "fuzziperipherals:turtle/sign_reader";
    public static final String RIDABLE = "fuzziperipherals:turtle/ridable";

    private static IIcon feeder;
    private static IIcon gardener;
    private static IIcon chunkLoader;
    private static IIcon compass;
    private static IIcon signReader;
    private static IIcon ridable;

    private TurtleUpgradeIcons() {}

    @SideOnly(Side.CLIENT)
    public static void registerIcons(IIconRegister register) {
        feeder = register.registerIcon(FEEDER);
        gardener = register.registerIcon(GARDENER);
        chunkLoader = register.registerIcon(CHUNK_LOADER);
        compass = register.registerIcon(COMPASS);
        signReader = register.registerIcon(SIGN_READER);
        ridable = register.registerIcon(RIDABLE);
    }

    @SideOnly(Side.CLIENT)
    public static IIcon feeder() {
        return feeder;
    }

    @SideOnly(Side.CLIENT)
    public static IIcon gardener() {
        return gardener;
    }

    @SideOnly(Side.CLIENT)
    public static IIcon chunkLoader() {
        return chunkLoader;
    }

    @SideOnly(Side.CLIENT)
    public static IIcon compass() {
        return compass;
    }

    @SideOnly(Side.CLIENT)
    public static IIcon signReader() {
        return signReader;
    }

    @SideOnly(Side.CLIENT)
    public static IIcon ridable() {
        return ridable;
    }

    /** Registers the six block-atlas sprites during texture-map stitching. */
    @SideOnly(Side.CLIENT)
    public static final class Stitcher {

        @SubscribeEvent
        public void onTextureStitch(TextureStitchEvent.Pre event) {
            if (event.map != null && event.map.getTextureType() == 0) {
                registerIcons(event.map);
            }
        }
    }
}
