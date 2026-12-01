package com.mrfuzzihead.fuzziperipherals;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/**
 * Forge configuration. Category and key names are part of the public contract; see docs/CONFIG.md.
 */
public final class Config {

    public static final String CATEGORY_CORE = "core";
    public static final String CATEGORY_DEBUG = "debug";

    public static boolean coreEnabled = true;
    public static boolean adaptersEnabled = true;
    public static boolean docsEnabled = true;
    public static boolean verboseAdapterLog = false;

    public static boolean debugEnabled = false;
    public static boolean commandsRequireOp = true;

    private static Configuration configuration;

    private Config() {}

    public static void synchronizeConfiguration(File configFile) {
        Configuration config = new Configuration(configFile);
        configuration = config;
        config.load();

        coreEnabled = config.getBoolean(
            "enabled",
            CATEGORY_CORE,
            coreEnabled,
            "Enable FuzziPeripherals content. False leaves the mod loaded but inert.");
        adaptersEnabled = config.getBoolean(
            "adapters",
            CATEGORY_CORE,
            adaptersEnabled,
            "Enable the annotation adapter engine. Hand-written peripherals are unaffected.");
        docsEnabled = config.getBoolean(
            "docs",
            CATEGORY_CORE,
            docsEnabled,
            "Expose getAdvancedMethodsData() and mount /fuzzip documentation on adapted peripherals.");
        verboseAdapterLog = config.getBoolean(
            "verboseAdapterLog",
            CATEGORY_CORE,
            verboseAdapterLog,
            "Log adapter registration and composition at INFO.");

        debugEnabled = config.getBoolean(
            "enabled",
            CATEGORY_DEBUG,
            debugEnabled,
            "Enable the debug_peripheral block and /fuzziperipherals dump. Intended for development.");
        commandsRequireOp = config.getBoolean(
            "commandsRequireOp",
            CATEGORY_DEBUG,
            commandsRequireOp,
            "Require permission level 2 for /fuzziperipherals dump and docs.");

        // The game-test harness needs the debug block without editing the config of a reused dev world.
        if (Boolean.getBoolean("fuzziperipherals.debug")) {
            debugEnabled = true;
        }

        if (config.hasChanged()) {
            config.save();
        }
    }

    public static Configuration getConfiguration() {
        return configuration;
    }

    public static void save() {
        if (configuration != null && configuration.hasChanged()) {
            configuration.save();
        }
    }
}
