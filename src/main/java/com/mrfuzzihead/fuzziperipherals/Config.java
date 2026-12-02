package com.mrfuzzihead.fuzziperipherals;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/**
 * Forge configuration. Category and key names are part of the public contract; see docs/CONFIG.md.
 */
public final class Config {

    public static final String CATEGORY_CORE = "core";
    public static final String CATEGORY_GENERIC = "generic";
    public static final String CATEGORY_SENSOR = "sensor";
    public static final String CATEGORY_ENVIRONMENT = "environment_sensor";
    public static final String CATEGORY_COMPUTER_UPGRADE = "computer_upgrade";
    public static final String CATEGORY_DEBUG = "debug";

    public static boolean coreEnabled = true;
    public static boolean adaptersEnabled = true;
    public static boolean docsEnabled = true;
    public static boolean verboseAdapterLog = false;

    public static boolean genericEnabled = true;
    public static boolean genericInventory = true;
    public static boolean genericFluid = true;
    public static boolean genericMachine = true;

    public static boolean sensorEnabled = true;
    public static int sensorRange = 5;
    public static int sensorStormRange = 5;
    public static int sensorMaxScanBlocks = 2048;
    public static boolean sensorEntityEvents = false;
    public static boolean sensorPlayerEvents = false;
    public static boolean sensorRedstone = false;

    public static boolean environmentSensorEnabled = true;

    public static boolean computerUpgradeEnabled = true;
    public static boolean computerUpgradeCrafting = true;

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

        genericEnabled = config.getBoolean(
            "enabled",
            CATEGORY_GENERIC,
            genericEnabled,
            "Enable generic adapters that add methods to existing blocks.");
        genericInventory = config.getBoolean(
            "inventory",
            CATEGORY_GENERIC,
            genericInventory,
            "Add find/count/sort/transfer and item metadata to IInventory peripherals.");
        genericFluid = config.getBoolean(
            "fluid",
            CATEGORY_GENERIC,
            genericFluid,
            "Add tank/fill/drain helpers to IFluidHandler peripherals.");
        genericMachine = config.getBoolean(
            "machine",
            CATEGORY_GENERIC,
            genericMachine,
            "Add a machine adapter for vanilla furnace state.");

        sensorEnabled = config
            .getBoolean("enabled", CATEGORY_SENSOR, sensorEnabled, "Enable the sensor block and its peripheral.");
        sensorRange = config.getInt("range", CATEGORY_SENSOR, sensorRange, 1, 64, "Normal sensor range in blocks.");
        sensorStormRange = config
            .getInt("stormRange", CATEGORY_SENSOR, sensorStormRange, 1, 64, "Sensor range during rain or thunder.");
        sensorMaxScanBlocks = config.getInt(
            "maxScanBlocks",
            CATEGORY_SENSOR,
            sensorMaxScanBlocks,
            1,
            32768,
            "Maximum blocks considered by sonicScan. Large scans are clamped to this budget.");

        sensorEntityEvents = config.getBoolean(
            "entityEvents",
            CATEGORY_SENSOR,
            sensorEntityEvents,
            "Queue entity_enter/entity_leave events while a computer is attached.");
        sensorPlayerEvents = config.getBoolean(
            "playerEvents",
            CATEGORY_SENSOR,
            sensorPlayerEvents,
            "Queue player_enter/player_leave events while a computer is attached.");
        sensorRedstone = config.getBoolean(
            "redstone",
            CATEGORY_SENSOR,
            sensorRedstone,
            "Emit a weak redstone signal while a living entity is in range.");

        environmentSensorEnabled = config.getBoolean(
            "enabled",
            CATEGORY_ENVIRONMENT,
            environmentSensorEnabled,
            "Enable the environment_sensor block and turtle upgrade.");

        computerUpgradeEnabled = config.getBoolean(
            "enabled",
            CATEGORY_COMPUTER_UPGRADE,
            computerUpgradeEnabled,
            "Enable the computer_upgrade item.");
        computerUpgradeCrafting = config.getBoolean(
            "crafting",
            CATEGORY_COMPUTER_UPGRADE,
            computerUpgradeCrafting,
            "Enable the computer upgrade recipe.");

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
