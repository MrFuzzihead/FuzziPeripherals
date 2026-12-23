package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.compat.postea.PosteaCompat;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;

/**
 * Optional Postea world-migration bridge. The Postea-facing entry method is annotated with FML's optional API
 * stripper, so a world without Postea never resolves Postea types; callers guard it with {@link Loader#isModLoaded}.
 */
public final class PosteaCompatModule implements IModule {

    public static final String ID = "postea_migration";
    public static final String POSTEA_MODID = "postea";

    private String status = "not registered";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean canLoad() {
        return canLoad(Config.coreEnabled, Config.posteaMigrationEnabled, Loader.isModLoaded(POSTEA_MODID));
    }

    static boolean canLoad(boolean coreEnabled, boolean migrationEnabled, boolean posteaLoaded) {
        return coreEnabled && migrationEnabled && posteaLoaded;
    }

    @Override
    public String getStatusDetail() {
        return statusDetail(
            Config.coreEnabled,
            Config.posteaMigrationEnabled,
            Loader.isModLoaded(POSTEA_MODID),
            status);
    }

    static String statusDetail(boolean coreEnabled, boolean migrationEnabled, boolean posteaLoaded, String status) {
        if (!coreEnabled) {
            return "core disabled";
        }
        if (!migrationEnabled) {
            return "disabled by migration.postea";
        }
        if (!posteaLoaded) {
            return "Postea is not installed";
        }
        return status;
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        if (!Loader.isModLoaded(POSTEA_MODID)) {
            return;
        }
        try {
            status = installCompat();
            FuzziPeripherals.LOG.info("Postea migration module: {}", status);
        } catch (LinkageError | RuntimeException e) {
            status = "registration failed (" + e.getClass()
                .getSimpleName() + ")";
            FuzziPeripherals.LOG.error(
                "Postea migration module could not load (Postea 1.4.0 API required); legacy worlds will be left untouched",
                e);
        }
    }

    /**
     * Kept in a separate method so FML's {@code @Optional.Method} transformer removes it when Postea is absent.
     */
    @Optional.Method(modid = POSTEA_MODID)
    private static String installCompat() {
        return PosteaCompat.install(Config.posteaMigrationVerboseLog);
    }
}
