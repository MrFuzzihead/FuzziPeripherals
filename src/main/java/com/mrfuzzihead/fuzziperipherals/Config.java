package com.mrfuzzihead.fuzziperipherals;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/**
 * Forge configuration. Category and key names are part of the public contract; see docs/CONFIG.md.
 */
public final class Config {

    public static final String CATEGORY_CORE = "core";
    public static final String CATEGORY_GENERIC = "generic";
    public static final String CATEGORY_FEATURE_GROUPS = "featuregroups";
    public static final String CATEGORY_SENSOR = "sensor";
    public static final String CATEGORY_ENVIRONMENT = "environment_sensor";
    public static final String CATEGORY_COMPUTER_UPGRADE = "computer_upgrade";
    public static final String CATEGORY_ITEM_SELECTOR = "item_selector";
    public static final String CATEGORY_PLAYER_INTERFACE = "player_interface";
    public static final String CATEGORY_PERIPHERAL_RACK = "peripheral_rack";
    public static final String CATEGORY_POCKET_CONTAINER = "pocket_container";
    public static final String CATEGORY_POCKET_MOTION = "pocket_motion";
    public static final String CATEGORY_TELEPORTER = "teleporter";
    public static final String CATEGORY_VANILLA = "vanilla";
    public static final String CATEGORY_AE2 = "ae2";
    public static final String CATEGORY_IC2 = "ic2";
    public static final String CATEGORY_RAILCRAFT = "railcraft";
    public static final String CATEGORY_TICKET_MACHINE = "ticket_machine";
    public static final String CATEGORY_THAUMCRAFT = "thaumcraft";
    public static final String CATEGORY_FORESTRY = "forestry";
    public static final String CATEGORY_BINNIE = "binnie";
    public static final String CATEGORY_BUILDCRAFT = "buildcraft";
    public static final String CATEGORY_ENDER_STORAGE = "enderstorage";
    public static final String CATEGORY_TINKERS_MECHWORKS = "tmechworks";
    public static final String CATEGORY_MFR = "mfr";
    public static final String CATEGORY_MYSTCRAFT = "mystcraft";
    public static final String CATEGORY_COMPUTERCRAFT = "computercraft";
    public static final String CATEGORY_COFH = "cofh";
    public static final String CATEGORY_THERMAL_EXPANSION = "thermal_expansion";
    public static final String CATEGORY_THERMAL_DYNAMICS = "thermal_dynamics";
    public static final String CATEGORY_TURTLE_UPGRADES = "turtle_upgrades";
    public static final String CATEGORY_TOOL_HOST = "tool_host";
    public static final String CATEGORY_DEBUG = "debug";
    public static final String CATEGORY_GLASSES = "glasses";
    public static final String CATEGORY_GLASSES_SURFACES = "glasses.surfaces";
    public static final String CATEGORY_GLASSES_WIDGETS = "glasses.widgets";
    public static final String CATEGORY_GLASSES_WORLD = "glasses.world";
    public static final String CATEGORY_GLASSES_HUD = "glasses.hud";
    public static final String CATEGORY_GLASSES_CAPTURE = "glasses.capture";
    public static final String CATEGORY_NEURAL = "neural";
    public static final String CATEGORY_NEURAL_MODULES = "neural.modules";
    public static final String CATEGORY_NEURAL_LINK = "neural.link";
    public static final String CATEGORY_NEURAL_CONTROL = "neural.control";
    public static final String CATEGORY_MIGRATION = "migration";

    public static boolean coreEnabled = true;
    public static boolean adaptersEnabled = true;
    public static boolean docsEnabled = true;
    public static boolean verboseAdapterLog = false;

    public static boolean genericEnabled = true;
    public static boolean genericInventory = true;
    public static boolean genericFluid = true;
    public static boolean genericMachine = true;
    public static boolean genericEnergy = true;
    public static boolean genericNoteBlock = true;
    public static String[] genericBlacklist = new String[0];
    public static String[] featureGroupBlacklist = new String[0];

    public static boolean sensorEnabled = true;
    public static boolean sensorCrafting = true;
    public static int sensorRange = 5;
    public static int sensorStormRange = 5;
    public static int sensorMaxScanBlocks = 2048;
    public static boolean sensorEntityEvents = false;
    public static boolean sensorPlayerEvents = false;
    public static boolean sensorRedstone = false;
    public static boolean sensorMetadata = true;

    public static boolean environmentSensorEnabled = true;
    public static boolean environmentSensorCrafting = true;

    public static boolean itemSelectorEnabled = true;
    public static boolean itemSelectorCrafting = true;

    public static boolean playerInterfaceEnabled = true;
    public static boolean playerInterfaceCrafting = true;
    public static boolean playerInterfaceRequireCard = true;
    public static boolean playerInterfaceLocalAccess = true;
    public static boolean peripheralRackEnabled = true;
    public static boolean peripheralRackCrafting = true;
    public static int peripheralRackSlots = 6;
    public static boolean peripheralRackTickModules = true;
    public static boolean pocketContainerEnabled = true;
    public static int pocketContainerSlots = 6;
    public static boolean pocketMotionDetectorEnabled = true;
    public static boolean pocketMotionDetectorCrafting = true;

    public static boolean teleporterEnabled = true;
    public static boolean teleporterCrafting = true;
    public static double teleporterPenalty = 2.0D;
    public static int teleporterCooldownTicks = 40;

    public static boolean vanillaEnabled = true;
    public static boolean ae2Enabled = true;
    public static boolean ae2Crafting = true;
    public static boolean ic2Enabled = true;
    public static boolean ic2Machines = true;
    public static boolean ic2Reactor = true;
    public static boolean ic2Crops = true;
    public static boolean ic2HeatKinetic = true;
    public static boolean ic2ItemMetadata = true;
    public static boolean railcraftEnabled = true;
    public static boolean railcraftBoilers = true;
    public static boolean railcraftTurbines = true;
    public static boolean railcraftMachines = true;
    public static boolean railcraftAnchors = true;
    public static boolean railcraftTriggers = true;
    public static boolean railcraftCarts = true;
    public static boolean railcraftFuel = true;
    public static boolean railcraftTickets = true;
    public static boolean ticketMachineEnabled = true;
    public static boolean ticketMachineCrafting = true;
    public static boolean thaumcraftEnabled = true;
    public static boolean thaumcraftAspects = true;
    public static boolean thaumcraftEssentia = true;
    public static boolean thaumcraftNodes = true;
    public static boolean thaumcraftDevices = true;
    public static boolean thaumcraftItems = true;
    public static boolean thaumcraftGolems = true;
    public static boolean forestryEnabled = true;
    public static boolean forestryBees = true;
    public static boolean forestryMachines = true;
    public static boolean forestryAnalyzer = true;
    public static boolean forestryFarming = true;
    public static boolean forestryEngines = true;
    public static boolean forestryItems = true;
    public static boolean forestryEntities = true;
    public static boolean forestryShowHiddenBees = false;
    public static boolean forestryShowHiddenMutations = false;
    public static boolean binnieEnabled = true;
    public static boolean binnieGenetics = true;
    public static boolean binnieMachines = true;
    public static boolean binnieAlveary = true;
    public static boolean binnieBotany = true;
    public static boolean binnieExtraTrees = true;
    public static boolean buildcraftEnabled = true;
    public static boolean buildcraftPipes = true;
    public static boolean buildcraftMachines = true;
    public static boolean buildcraftFacades = true;
    public static boolean buildcraftRobots = true;
    public static boolean enderStorageEnabled = true;
    public static boolean tinkersMechworksEnabled = true;
    public static boolean mfrEnabled = true;
    public static boolean mystcraftEnabled = true;
    public static boolean computercraftMetadata = true;
    public static boolean cofhEnabled = true;
    public static boolean cofhInventory = true;
    public static boolean cofhTile = true;
    public static boolean cofhTransport = true;
    public static boolean cofhItems = true;
    public static boolean thermalExpansionEnabled = true;
    public static boolean thermalExpansionMachines = true;
    public static boolean thermalExpansionTesseract = true;
    public static boolean thermalExpansionStorage = true;
    public static boolean thermalExpansionLight = true;
    public static boolean thermalDynamicsEnabled = true;
    public static boolean thermalDynamicsDucts = true;
    public static boolean thermalDynamicsAttachments = true;

    public static boolean turtleShearsEnabled = true;
    public static boolean turtleXpEnabled = true;
    public static boolean turtleFeederEnabled = true;
    public static boolean turtleGardenerEnabled = true;
    public static boolean turtleDispenserEnabled = true;
    public static boolean turtleDispenserAllowDestructive = true;
    public static boolean turtleChunkLoaderEnabled = true;
    public static int turtleChunkLoaderRadius = 1;
    public static boolean turtleCompassEnabled = true;
    public static boolean turtleSignReaderEnabled = true;
    public static boolean turtleRidableEnabled = true;
    public static int turtleRidableFuelPerMove = 1;

    public static boolean computerUpgradeEnabled = true;
    public static boolean computerUpgradeCrafting = true;

    public static boolean toolHostEnabled = true;
    public static boolean toolManipulatorEnabled = true;
    public static boolean toolHostCrafting = true;
    public static int toolHostDigFactor = 10;
    public static boolean toolHostAllowDig = true;
    public static boolean toolHostAllowAttack = true;
    public static boolean toolHostAllowUse = true;
    public static boolean toolHostAllowPlace = true;
    public static boolean toolHostAllowBucket = true;
    public static boolean toolHostAllowPortalGun = true;
    public static boolean toolHostAllowEmptyHandEntity = true;
    public static boolean toolHostAllowEmptyHandEntityPlayers = false;

    public static boolean debugEnabled = false;
    public static boolean glassesEnabled = true;
    public static boolean glassesCrafting = true;
    public static boolean glassesBaublesEnabled = true;
    public static boolean glassesBaublesOnly = false;
    public static boolean glassesDebugHostEnabled = false;
    /** W3b interactive widgets are enabled by default; packs and tests may disable them. */
    public static boolean glassesWidgetsEnabled = true;
    /** W4b world-space objects are enabled by default; packs and tests may disable them. */
    public static boolean glassesWorldEnabled = true;
    public static int glassesMaxObjects = 256;
    /** Maximum world-space objects (roots, anchors, groups and drawables) per glasses surface. */
    public static int glassesMaxWorldObjects = 64;
    /** Maximum world hierarchy depth, counting a root or anchor as one level. */
    public static int glassesMaxWorldDepth = 4;
    /** Maximum local world coordinate, endpoint or drawable size in blocks. */
    public static int glassesMaxWorldExtent = 256;
    /** Maximum world frame width or height in pixels. */
    public static int glassesMaxWorldFrameSize = 512;
    public static int glassesWorldMaxRange = 128;
    public static int glassesWorldFade = 16;
    public static int glassesWorldDefaultInterpolationTicks = 2;
    public static int glassesMaxWorldInterpolationTicks = 20;
    public static int glassesMaxGroupDepth = 8;
    public static int glassesMaxGroups = 64;
    public static int glassesMaxChildrenPerGroup = 64;
    public static int glassesMaxId = 1 << 20;
    public static int glassesMaxRelativeDimension = 4096;
    public static int glassesMaxComposedCoordinate = 32768;
    public static int glassesMaxTextLength = 256;
    public static int glassesMaxLines = 64;
    public static int glassesMaxItemIcons = 64;
    public static int glassesMaxPolygonPoints = 64;
    public static int glassesMaxFluidIcons = 64;
    public static int glassesMaxTextureObjects = 32;
    public static int glassesMaxTexturePathLength = 128;
    public static int glassesMaxTextureSize = 512;
    public static String glassesTextureNamespaces = "minecraft,fuzziperipherals";
    public static int glassesSnapshotChunkBytes = 24576;
    public static int glassesMaxSnapshotChunks = 64;
    public static int glassesMaxMessages = 16;
    public static int glassesMaxMessageLength = 128;
    public static int glassesMaxMessageBytes = 8192;
    /** Maximum interactive widget objects (buttons and text fields) per glasses surface. */
    public static int glassesMaxWidgets = 32;
    /** Maximum Unicode code points in a button label. */
    public static int glassesMaxWidgetLabelLength = 128;
    /** Maximum Unicode code points in a text field or widget input payload. */
    public static int glassesMaxWidgetTextLength = 128;
    /** Maximum widget input actions accepted per player per second. */
    public static int glassesMaxWidgetInputsPerSecond = 32;
    /** Maximum UTF-8 bytes in one widget input or state text payload. */
    public static int glassesMaxWidgetInputBytes = 1024;
    public static int glassesInputEventsPerTick = 64;
    public static int glassesDragEventsPerSecond = 20;
    public static int glassesMaxResolutionRepliesPerSecond = 4;
    public static int glassesMaxResolution = 8192;
    public static int glassesResolutionTimeoutMillis = 10000;
    /** Item-hosted neural interface computer and Brain bauble. */
    public static boolean neuralEnabled = true;
    public static boolean neuralCrafting = true;
    public static boolean neuralDebugHotkeyEnabled = true;
    /**
     * DEBUGGING ONLY: opt-in for the temporary Neural Debug Connector item and local 8-block mob terminal opener
     * (default false; do not enable for normal play).
     */
    public static boolean neuralDebugConnectorEnabled = false;
    public static int neuralOpenRequestsPerSecond = 2;
    public static boolean neuralAuditLog = false;
    /** Maximum installed neural module slots stored on one neural interface item. */
    public static int neuralMaxModules = 5;
    /** Maximum serialized NBT bytes of data stored for one neural module. */
    public static int neuralMaxModuleDataBytes = 4096;
    /** Maximum peripheral hardware slots in a Neural Peripheral Bay module. */
    public static int neuralRackSlots = 3;
    /** Exact module IDs permitted when nonempty; empty allows all registered modules. */
    public static String[] neuralModuleAllowlist = new String[0];
    /** Exact module IDs always denied; the denylist wins over the allowlist. */
    public static String[] neuralModuleDenylist = new String[0];
    /** Opt-out master gate for physical Neural Link modules, pairing and remote mobile-host terminal links. */
    public static boolean neuralLinkEnabled = true;
    /** Maximum stored neural link endpoints per controller module (1-32). */
    public static int neuralLinkMaxEndpoints = 8;
    /** Maximum controller-to-endpoint pairing range in blocks (1.0-32.0). */
    public static float neuralLinkPairRange = 8.0F;
    /** Opt-out master gate for the built-in Neural Control module (enabled by default). */
    public static boolean neuralControlEnabled = true;
    /** Maximum successful neural control actions per activation in one 20-tick window. */
    public static int neuralControlMaxActionsPerSecond = 4;
    /** Minimum ticks between successful neural control actions; 0 disables cooldown spacing. */
    public static int neuralControlActionCooldownTicks = 2;
    /** Maximum absolute pitch in degrees accepted by look and launch. */
    public static int neuralControlLookMaxPitch = 90;
    /** Maximum launch power in blocks per tick applied along the look direction. */
    public static float neuralControlLaunchMaxPower = 1.0F;
    /** Maximum horizontal walk vector magnitude in blocks per tick. */
    public static float neuralControlWalkRange = 8.0F;
    /** Maximum horizontal walk speed in blocks per tick. */
    public static float neuralControlWalkMaxSpeed = 1.0F;
    /** Maximum item use duration in ticks accepted by neural control use. */
    public static int neuralControlUseMaxDuration = 200;
    /**
     * Opt-out gate for real neural control block digging (enabled by default in K5a); false disables dig with a clear
     * error.
     */
    public static boolean neuralControlDiggingEnabled = true;
    /** Maximum dig duration in ticks accepted by neural control dig. */
    public static int neuralControlDigMaxDuration = 200;
    /**
     * Opt-out gate for real neural control mob use capability interactions (enabled by default in K5a); false disables
     * mob
     * use with a clear error.
     */
    public static boolean neuralControlMobUseEnabled = true;
    /** Opt-out gate for K5b movement and steering actions (enabled by default). */
    public static boolean neuralControlMovementControlEnabled = true;
    /** Opt-out gate for K5b combat/entity actions (enabled by default). */
    public static boolean neuralControlCombatControlEnabled = true;
    /** Opt-out gate for K5b mob capability actions (enabled by default). */
    public static boolean neuralControlCapabilitiesEnabled = true;
    /** Opt-out gate for K5b self-only damage/heal actions (enabled by default). */
    public static boolean neuralControlVitalsEnabled = true;
    /** Maximum neural control damage/heal amount per action. */
    public static float neuralControlVitalsMaxAmount = 20.0F;
    /** Maximum neural control follow distance in blocks. */
    public static float neuralControlFollowMaxDistance = 16.0F;
    /** Maximum neural control guard radius in blocks. */
    public static float neuralControlGuardMaxRadius = 32.0F;
    /**
     * Opt-out gate for real neural control swing entity attacks (enabled by default in K4); false restores
     * animation-only
     * swing.
     */
    public static boolean neuralControlSwingAttackEnabled = true;
    /**
     * Opt-out gate for real player-host neural control use world interaction (enabled by default in K4); false restores
     * animation-only use.
     */
    public static boolean neuralControlUseWorldInteractionEnabled = true;
    /** Opt-out gate for neural control teleport advanced action (enabled by default in K4). */
    public static boolean neuralControlTeleportEnabled = true;
    /** Maximum absolute per-axis neural control teleport offset in blocks. */
    public static float neuralControlTeleportRange = 8.0F;
    /** Opt-out gate for neural control creeper explosion advanced action (enabled by default in K4). */
    public static boolean neuralControlExplodeEnabled = true;
    /** Opt-out gate for host-specific neural control shoot advanced actions (enabled by default in K4). */
    public static boolean neuralControlShootEnabled = true;
    /** Maximum neural control shoot potency for skeleton and witch hosts. */
    public static float neuralControlShootMaxPotency = 1.0F;
    /** Opt-out gate for neural control minecart propel advanced action (enabled by default in K4). */
    public static boolean neuralControlPropelEnabled = true;
    /** Maximum absolute neural control minecart propel value. */
    public static float neuralControlPropelMax = 2.0F;
    /**
     * Opt-out gate for neural control target, navigation, turn and jump advanced actions (enabled by default in K4).
     */
    public static boolean neuralControlTargetingEnabled = true;
    /** Maximum neural control targeting and relative movement target range in blocks. */
    public static float neuralControlTargetRange = 32.0F;
    public static boolean commandsRequireOp = true;
    /** Register optional Postea legacy-world migrations when Postea is installed. */
    public static boolean posteaMigrationEnabled = true;
    /** Log every mapping decision and skipped legacy mapping at INFO. */
    public static boolean posteaMigrationVerboseLog = false;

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
        genericEnergy = config.getBoolean(
            "energy",
            CATEGORY_GENERIC,
            genericEnergy,
            "Add optional CoFH RF and IC2 EU energy methods to energy peripherals.");
        genericNoteBlock = config.getBoolean(
            "noteBlock",
            CATEGORY_GENERIC,
            genericNoteBlock,
            "Add stateful note/instrument methods to vanilla note blocks.");
        genericBlacklist = config.getStringList(
            "blacklist",
            CATEGORY_GENERIC,
            genericBlacklist,
            "Tile entity classes that must never be adapted.");
        featureGroupBlacklist = config.getStringList(
            "blacklist",
            CATEGORY_FEATURE_GROUPS,
            featureGroupBlacklist,
            "Feature groups to disable, as group or group:ComputerCraft.");
        com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterBlacklist.reload(genericBlacklist);
        com.mrfuzzihead.fuzziperipherals.core.adapter.FeatureGroups.reload(featureGroupBlacklist);

        sensorEnabled = config
            .getBoolean("enabled", CATEGORY_SENSOR, sensorEnabled, "Enable the sensor block and its peripheral.");
        sensorCrafting = config
            .getBoolean("crafting", CATEGORY_SENSOR, sensorCrafting, "Enable the sensor crafting recipe.");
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
        sensorMetadata = config.getBoolean(
            "metadata",
            CATEGORY_SENSOR,
            sensorMetadata,
            "Include optional mod-specific entity metadata in sensor results.");

        environmentSensorEnabled = config.getBoolean(
            "enabled",
            CATEGORY_ENVIRONMENT,
            environmentSensorEnabled,
            "Enable the environment_sensor block and turtle upgrade.");
        environmentSensorCrafting = config.getBoolean(
            "crafting",
            CATEGORY_ENVIRONMENT,
            environmentSensorCrafting,
            "Enable the environment_sensor crafting recipe.");

        itemSelectorEnabled = config.getBoolean(
            "enabled",
            CATEGORY_ITEM_SELECTOR,
            itemSelectorEnabled,
            "Enable the item_selector block, GUI and peripheral.");
        itemSelectorCrafting = config.getBoolean(
            "crafting",
            CATEGORY_ITEM_SELECTOR,
            itemSelectorCrafting,
            "Enable the item_selector crafting recipe.");

        playerInterfaceEnabled = config.getBoolean(
            "enabled",
            CATEGORY_PLAYER_INTERFACE,
            playerInterfaceEnabled,
            "Enable the player_interface block and its peripheral.");
        playerInterfaceCrafting = config.getBoolean(
            "crafting",
            CATEGORY_PLAYER_INTERFACE,
            playerInterfaceCrafting,
            "Enable player_interface and permission_card crafting recipes.");
        playerInterfaceRequireCard = config.getBoolean(
            "requireCard",
            CATEGORY_PLAYER_INTERFACE,
            playerInterfaceRequireCard,
            "Require a matching permission card for all remote player access.");
        playerInterfaceLocalAccess = config.getBoolean(
            "localAccess",
            CATEGORY_PLAYER_INTERFACE,
            playerInterfaceLocalAccess,
            "Expose the inventory of a player standing on the block and emit player_on/player_off.");

        peripheralRackEnabled = config.getBoolean(
            "enabled",
            CATEGORY_PERIPHERAL_RACK,
            peripheralRackEnabled,
            "Enable the peripheral_rack block and its Lua wrapper.");
        peripheralRackCrafting = config.getBoolean(
            "crafting",
            CATEGORY_PERIPHERAL_RACK,
            peripheralRackCrafting,
            "Enable the peripheral_rack crafting recipe.");
        peripheralRackSlots = config.getInt(
            "slots",
            CATEGORY_PERIPHERAL_RACK,
            peripheralRackSlots,
            1,
            6,
            "Number of peripheral module slots in a rack.");
        peripheralRackTickModules = config.getBoolean(
            "tick_modules",
            CATEGORY_PERIPHERAL_RACK,
            peripheralRackTickModules,
            "Tick contained module tiles.");
        pocketContainerEnabled = config.getBoolean(
            "enabled",
            CATEGORY_POCKET_CONTAINER,
            pocketContainerEnabled,
            "Enable the pocket peripheral container upgrade.");
        pocketContainerSlots = config.getInt(
            "slots",
            CATEGORY_POCKET_CONTAINER,
            pocketContainerSlots,
            1,
            6,
            "Maximum contained pocket upgrades.");
        pocketMotionDetectorEnabled = config.getBoolean(
            "enabled",
            CATEGORY_POCKET_MOTION,
            pocketMotionDetectorEnabled,
            "Enable the motion-detector pocket upgrade.");
        pocketMotionDetectorCrafting = config.getBoolean(
            "crafting",
            CATEGORY_POCKET_MOTION,
            pocketMotionDetectorCrafting,
            "Enable the motion-detector crafting recipe.");
        teleporterEnabled = config.getBoolean(
            "enabled",
            CATEGORY_TELEPORTER,
            teleporterEnabled,
            "Enable the teleporter anchor, linker and upgrade items.");
        teleporterCrafting = config.getBoolean(
            "crafting",
            CATEGORY_TELEPORTER,
            teleporterCrafting,
            "Enable teleporter, linker and upgrade recipes.");
        teleporterPenalty = config.getFloat(
            "fuelPenalty",
            CATEGORY_TELEPORTER,
            2.0F,
            0.0F,
            1000.0F,
            "Fuel multiplier applied to distance and dimension cost.");
        teleporterCooldownTicks = config.getInt(
            "cooldownTicks",
            CATEGORY_TELEPORTER,
            40,
            0,
            72000,
            "Cooldown in ticks between successful teleports on one anchor.");

        vanillaEnabled = config.getBoolean(
            "enabled",
            CATEGORY_VANILLA,
            vanillaEnabled,
            "Enable decorator-only adapters for vanilla blocks (signs, beacons, comparators, sensors, spawners, jukeboxes, skulls and flower pots).");
        ae2Enabled = config.getBoolean(
            "enabled",
            CATEGORY_AE2,
            ae2Enabled,
            "Enable the Applied Energistics 2 ME Bridge block and adapter when AE2 is installed.");
        ae2Crafting = config.getBoolean("crafting", CATEGORY_AE2, ae2Crafting, "Enable the ME Bridge crafting recipe.");
        ic2Enabled = config.getBoolean(
            "enabled",
            CATEGORY_IC2,
            ic2Enabled,
            "Enable IndustrialCraft 2 machine, reactor, crop, heat/kinetic and item metadata integration when IC2 is installed.");
        ic2Machines = config
            .getBoolean("machines", CATEGORY_IC2, ic2Machines, "Add electric-machine progress and energy methods.");
        ic2Reactor = config
            .getBoolean("reactor", CATEGORY_IC2, ic2Reactor, "Add IC2 reactor and reactor-chamber state methods.");
        ic2Crops = config
            .getBoolean("crops", CATEGORY_IC2, ic2Crops, "Add crop-tile statistics and crop-card metadata.");
        ic2HeatKinetic = config.getBoolean(
            "heat_kinetic",
            CATEGORY_IC2,
            ic2HeatKinetic,
            "Add IC2 heat-source and kinetic-source capacity methods.");
        ic2ItemMetadata = config.getBoolean(
            "item_metadata",
            CATEGORY_IC2,
            ic2ItemMetadata,
            "Add IC2 electric-item metadata to inventory item details.");
        railcraftEnabled = config.getBoolean(
            "enabled",
            CATEGORY_RAILCRAFT,
            railcraftEnabled,
            "Enable Railcraft boiler, turbine, trigger, cart, fuel and ticket metadata integration.");
        railcraftBoilers = config
            .getBoolean("boilers", CATEGORY_RAILCRAFT, railcraftBoilers, "Add boiler firebox state and heat methods.");
        railcraftTurbines = config.getBoolean(
            "turbines",
            CATEGORY_RAILCRAFT,
            railcraftTurbines,
            "Add steam turbine rotor and output methods.");
        railcraftMachines = config.getBoolean(
            "machines",
            CATEGORY_RAILCRAFT,
            railcraftMachines,
            "Add coke oven, blast furnace, steam oven, rolling machine, rock crusher and steam engine state methods.");
        railcraftAnchors = config.getBoolean(
            "anchors",
            CATEGORY_RAILCRAFT,
            railcraftAnchors,
            "Add world/personal anchor fuel, ticket and sentinel methods.");
        railcraftTriggers = config.getBoolean(
            "triggers",
            CATEGORY_RAILCRAFT,
            railcraftTriggers,
            "Add Railcraft BuildCraft trigger interfaces as peripheral methods.");
        railcraftCarts = config.getBoolean(
            "carts",
            CATEGORY_RAILCRAFT,
            railcraftCarts,
            "Add Railcraft cart metadata to sensor entity results.");
        railcraftFuel = config.getBoolean(
            "fuel",
            CATEGORY_RAILCRAFT,
            railcraftFuel,
            "Add Railcraft boiler fuel metadata to inventory item details.");
        railcraftTickets = config.getBoolean(
            "tickets",
            CATEGORY_RAILCRAFT,
            railcraftTickets,
            "Add Railcraft routing-ticket metadata to inventory item details.");
        ticketMachineEnabled = config.getBoolean(
            "enabled",
            CATEGORY_TICKET_MACHINE,
            ticketMachineEnabled,
            "Enable the Railcraft ticket machine block and peripheral.");
        ticketMachineCrafting = config.getBoolean(
            "crafting",
            CATEGORY_TICKET_MACHINE,
            ticketMachineCrafting,
            "Enable the ticket machine recipe.");
        thaumcraftEnabled = config.getBoolean(
            "enabled",
            CATEGORY_THAUMCRAFT,
            thaumcraftEnabled,
            "Enable Thaumcraft aspect, essentia, node, device, item and golem integration.");
        thaumcraftAspects = config
            .getBoolean("aspects", CATEGORY_THAUMCRAFT, thaumcraftAspects, "Add read-only aspect-container methods.");
        thaumcraftEssentia = config.getBoolean(
            "essentia",
            CATEGORY_THAUMCRAFT,
            thaumcraftEssentia,
            "Add read-only essentia-transport methods.");
        thaumcraftNodes = config.getBoolean(
            "nodes",
            CATEGORY_THAUMCRAFT,
            thaumcraftNodes,
            "Add read-only node type, modifier and vis-base methods.");
        thaumcraftDevices = config.getBoolean(
            "devices",
            CATEGORY_THAUMCRAFT,
            thaumcraftDevices,
            "Add Thaumcraft jar, alembic, bore, ear, deconstructor, crucible, furnace, lamp, mirror and related device methods.");
        thaumcraftItems = config.getBoolean(
            "items",
            CATEGORY_THAUMCRAFT,
            thaumcraftItems,
            "Add Thaumcraft aspect, essentia-container, focus, runic and goggles item metadata.");
        thaumcraftGolems = config.getBoolean(
            "golems",
            CATEGORY_THAUMCRAFT,
            thaumcraftGolems,
            "Add read-only golem metadata to sensor entity results.");
        forestryEnabled = config.getBoolean(
            "enabled",
            CATEGORY_FORESTRY,
            forestryEnabled,
            "Enable Forestry bee, machine, analyzer, farm, engine, item and entity integration.");
        forestryBees = config.getBoolean(
            "bees",
            CATEGORY_FORESTRY,
            forestryBees,
            "Add bee-housing state and breeding catalogue methods.");
        forestryMachines = config.getBoolean(
            "machines",
            CATEGORY_FORESTRY,
            forestryMachines,
            "Add shared progress and energy methods for Forestry powered machines, plus raintank and worktable state.");
        forestryAnalyzer = config.getBoolean(
            "analyzer",
            CATEGORY_FORESTRY,
            forestryAnalyzer,
            "Add analyzer display and individual methods.");
        forestryFarming = config.getBoolean(
            "farming",
            CATEGORY_FORESTRY,
            forestryFarming,
            "Add multi-farm layout, fertilizer and logic methods.");
        forestryEngines = config.getBoolean(
            "engines",
            CATEGORY_FORESTRY,
            forestryEngines,
            "Add Forestry engine output, heat and burn state.");
        forestryItems = config.getBoolean(
            "items",
            CATEGORY_FORESTRY,
            forestryItems,
            "Add Forestry individual metadata to inventory item details.");
        forestryEntities = config.getBoolean(
            "entities",
            CATEGORY_FORESTRY,
            forestryEntities,
            "Add bee and butterfly metadata to sensor entity results.");
        forestryShowHiddenBees = config.getBoolean(
            "showHiddenBees",
            CATEGORY_FORESTRY,
            forestryShowHiddenBees,
            "Include secret bee species in listAllSpecies().");
        forestryShowHiddenMutations = config.getBoolean(
            "showHiddenMutations",
            CATEGORY_FORESTRY,
            forestryShowHiddenMutations,
            "Include secret mutations in breeding catalogue methods.");
        binnieEnabled = config.getBoolean(
            "enabled",
            CATEGORY_BINNIE,
            binnieEnabled,
            "Enable Binnie genetics, machine, alveary, botany, Extra Trees and metadata integration.");
        binnieGenetics = config.getBoolean(
            "genetics",
            CATEGORY_BINNIE,
            binnieGenetics,
            "Add Binnie flower/individual and gene/serum metadata.");
        binnieMachines = config.getBoolean(
            "machines",
            CATEGORY_BINNIE,
            binnieMachines,
            "Add Binnie machine package, process, power and tank methods.");
        binnieAlveary = config.getBoolean(
            "alveary",
            CATEGORY_BINNIE,
            binnieAlveary,
            "Add structure-safe Binnie Extra Bees alveary state.");
        binnieBotany = config.getBoolean("botany", CATEGORY_BINNIE, binnieBotany, "Add Binnie flower and soil state.");
        binnieExtraTrees = config
            .getBoolean("extraTrees", CATEGORY_BINNIE, binnieExtraTrees, "Add Extra Trees wood/plank metadata.");
        buildcraftEnabled = config.getBoolean(
            "enabled",
            CATEGORY_BUILDCRAFT,
            buildcraftEnabled,
            "Enable BuildCraft pipe, machine, facade and robot integration when BuildCraft is installed.");
        buildcraftPipes = config.getBoolean(
            "pipes",
            CATEGORY_BUILDCRAFT,
            buildcraftPipes,
            "Add BuildCraft pipe type, colour, wire, gate and pluggable state methods.");
        buildcraftMachines = config.getBoolean(
            "machines",
            CATEGORY_BUILDCRAFT,
            buildcraftMachines,
            "Add BuildCraft work state and control-mode methods.");
        buildcraftFacades = config.getBoolean(
            "facades",
            CATEGORY_BUILDCRAFT,
            buildcraftFacades,
            "Add BuildCraft facade metadata to inventory item details.");
        buildcraftRobots = config.getBoolean(
            "robots",
            CATEGORY_BUILDCRAFT,
            buildcraftRobots,
            "Add BuildCraft robot metadata to sensor entity results.");
        cofhEnabled = config.getBoolean(
            "enabled",
            CATEGORY_COFH,
            cofhEnabled,
            "Enable CoFH inventory, tile, transport and item integration when CoFH Core is installed.");
        cofhInventory = config
            .getBoolean("inventory", CATEGORY_COFH, cofhInventory, "Add CoFH inventory helper methods.");
        cofhTile = config.getBoolean(
            "tile",
            CATEGORY_COFH,
            cofhTile,
            "Add CoFH tile facing, side, redstone, security and augmentation methods.");
        cofhTransport = config
            .getBoolean("transport", CATEGORY_COFH, cofhTransport, "Add CoFH transport metadata and helper methods.");
        cofhItems = config
            .getBoolean("items", CATEGORY_COFH, cofhItems, "Add CoFH item metadata to inventory item details.");
        thermalExpansionEnabled = config.getBoolean(
            "enabled",
            CATEGORY_THERMAL_EXPANSION,
            thermalExpansionEnabled,
            "Enable Thermal Expansion integration when CoFH Core and Thermal Expansion are installed.");
        thermalExpansionMachines = config.getBoolean(
            "machines",
            CATEGORY_THERMAL_EXPANSION,
            thermalExpansionMachines,
            "Add Thermal Expansion machine and dynamo methods.");
        thermalExpansionTesseract = config.getBoolean(
            "tesseract",
            CATEGORY_THERMAL_EXPANSION,
            thermalExpansionTesseract,
            "Add Thermal Expansion tesseract frequency and state methods.");
        thermalExpansionStorage = config.getBoolean(
            "storage",
            CATEGORY_THERMAL_EXPANSION,
            thermalExpansionStorage,
            "Add Thermal Expansion cache and tank state methods.");
        thermalExpansionLight = config.getBoolean(
            "light",
            CATEGORY_THERMAL_EXPANSION,
            thermalExpansionLight,
            "Add Thermal Expansion light state methods.");
        thermalDynamicsEnabled = config.getBoolean(
            "enabled",
            CATEGORY_THERMAL_DYNAMICS,
            thermalDynamicsEnabled,
            "Enable Thermal Dynamics duct and attachment integration when CoFH Core, Thermal Foundation and Thermal Dynamics are installed.");
        thermalDynamicsDucts = config.getBoolean(
            "ducts",
            CATEGORY_THERMAL_DYNAMICS,
            thermalDynamicsDucts,
            "Add Thermal Dynamics duct state and transport methods.");
        thermalDynamicsAttachments = config.getBoolean(
            "attachments",
            CATEGORY_THERMAL_DYNAMICS,
            thermalDynamicsAttachments,
            "Add Thermal Dynamics attachment state methods.");
        enderStorageEnabled = config.getBoolean(
            "enabled",
            CATEGORY_ENDER_STORAGE,
            enderStorageEnabled,
            "Enable EnderStorage frequency and colour integration when EnderStorage is installed.");
        tinkersMechworksEnabled = config.getBoolean(
            "enabled",
            CATEGORY_TINKERS_MECHWORKS,
            tinkersMechworksEnabled,
            "Enable Tinkers' Mechworks drawbridge integration when Tinkers' Mechworks is installed.");
        mfrEnabled = config.getBoolean(
            "enabled",
            CATEGORY_MFR,
            mfrEnabled,
            "Enable MineFactory Reloaded machine, chunk loader, deep storage and Safari Net integration when MFR is installed.");
        mystcraftEnabled = config.getBoolean(
            "enabled",
            CATEGORY_MYSTCRAFT,
            mystcraftEnabled,
            "Enable Mystcraft v2 writing desk, notebook and book/page metadata integration when Mystcraft is installed.");
        computercraftMetadata = config.getBoolean(
            "metadata",
            CATEGORY_COMPUTERCRAFT,
            computercraftMetadata,
            "Add ComputerCraft computer, turtle, disk and printout item metadata.");

        turtleShearsEnabled = config.getBoolean(
            "shears",
            CATEGORY_TURTLE_UPGRADES,
            turtleShearsEnabled,
            "Enable the standalone Shears turtle upgrade.");
        turtleXpEnabled = config.getBoolean(
            "xp",
            CATEGORY_TURTLE_UPGRADES,
            turtleXpEnabled,
            "Enable the XP storage/collection/enchanting turtle upgrade.");
        turtleFeederEnabled = config
            .getBoolean("feeder", CATEGORY_TURTLE_UPGRADES, turtleFeederEnabled, "Enable the Feeder turtle upgrade.");
        turtleGardenerEnabled = config.getBoolean(
            "gardener",
            CATEGORY_TURTLE_UPGRADES,
            turtleGardenerEnabled,
            "Enable the Gardener turtle upgrade.");
        turtleDispenserEnabled = config.getBoolean(
            "dispenser",
            CATEGORY_TURTLE_UPGRADES,
            turtleDispenserEnabled,
            "Enable the Dispenser turtle upgrade.");
        turtleDispenserAllowDestructive = config.getBoolean(
            "dispenser_allow_destructive",
            CATEGORY_TURTLE_UPGRADES,
            turtleDispenserAllowDestructive,
            "Allow the Dispenser turtle upgrade to dispense TNT, fire charges, flint and steel, and lava buckets.");
        turtleChunkLoaderEnabled = config.getBoolean(
            "chunk_loader",
            CATEGORY_TURTLE_UPGRADES,
            turtleChunkLoaderEnabled,
            "Enable the Chunk Loader turtle upgrade.");
        turtleChunkLoaderRadius = config.getInt(
            "chunk_loader_radius",
            CATEGORY_TURTLE_UPGRADES,
            turtleChunkLoaderRadius,
            0,
            8,
            "Chunk radius around the turtle; clamped again by Forge's ticket chunk limit.");
        turtleCompassEnabled = config.getBoolean(
            "compass",
            CATEGORY_TURTLE_UPGRADES,
            turtleCompassEnabled,
            "Enable the Compass turtle upgrade.");
        turtleSignReaderEnabled = config.getBoolean(
            "sign_reader",
            CATEGORY_TURTLE_UPGRADES,
            turtleSignReaderEnabled,
            "Enable the Sign Reader turtle upgrade.");
        turtleRidableEnabled = config.getBoolean(
            "ridable",
            CATEGORY_TURTLE_UPGRADES,
            turtleRidableEnabled,
            "Enable the Ridable turtle upgrade and its mount entity.");
        turtleRidableFuelPerMove = config.getInt(
            "ridable_fuel",
            CATEGORY_TURTLE_UPGRADES,
            turtleRidableFuelPerMove,
            0,
            100,
            "Fuel consumed per forward/up/down movement while riding a Ridable turtle.");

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

        toolHostEnabled = config
            .getBoolean("enabled", CATEGORY_TOOL_HOST, toolHostEnabled, "Enable the Tool Host turtle upgrade.");
        toolManipulatorEnabled = config.getBoolean(
            "manipulator",
            CATEGORY_TOOL_HOST,
            toolManipulatorEnabled,
            "Enable the Tool Manipulator turtle upgrade and its peripheral.");
        toolHostCrafting = config.getBoolean(
            "crafting",
            CATEGORY_TOOL_HOST,
            toolHostCrafting,
            "Enable crafting recipes for the Tool Host and Tool Manipulator.");
        toolHostDigFactor = config.getInt(
            "digFactor",
            CATEGORY_TOOL_HOST,
            toolHostDigFactor,
            1,
            100,
            "Number of partial dig steps per turtle.dig() call.");
        toolHostAllowDig = config
            .getBoolean("allowDig", CATEGORY_TOOL_HOST, toolHostAllowDig, "Allow the Tool Host to dig blocks.");
        toolHostAllowAttack = config.getBoolean(
            "allowAttack",
            CATEGORY_TOOL_HOST,
            toolHostAllowAttack,
            "Allow the Tool Host to attack entities.");
        toolHostAllowUse = config.getBoolean(
            "allowUse",
            CATEGORY_TOOL_HOST,
            toolHostAllowUse,
            "Allow the Tool Manipulator to use items and interact with blocks/entities.");
        toolHostAllowPlace = config.getBoolean(
            "allowPlace",
            CATEGORY_TOOL_HOST,
            toolHostAllowPlace,
            "Allow the Tool Manipulator to place blocks.");
        toolHostAllowBucket = config.getBoolean(
            "allowBucket",
            CATEGORY_TOOL_HOST,
            toolHostAllowBucket,
            "Allow the Tool Manipulator to fill and pour buckets.");
        toolHostAllowPortalGun = config.getBoolean(
            "allowPortalGun",
            CATEGORY_TOOL_HOST,
            toolHostAllowPortalGun,
            "Allow the Tool Manipulator to fire PortalGun portals when PortalGun is installed.");
        toolHostAllowEmptyHandEntity = config.getBoolean(
            "allowEmptyHandEntity",
            CATEGORY_TOOL_HOST,
            toolHostAllowEmptyHandEntity,
            "Allow empty-hand entity interaction. Opt-out; player targets remain separately gated.");
        toolHostAllowEmptyHandEntityPlayers = config.getBoolean(
            "allowEmptyHandEntityPlayers",
            CATEGORY_TOOL_HOST,
            toolHostAllowEmptyHandEntityPlayers,
            "Allow empty-hand interaction with EntityPlayer targets. Requires allowEmptyHandEntity.");

        debugEnabled = config.getBoolean(
            "enabled",
            CATEGORY_DEBUG,
            debugEnabled,
            "Enable the debug_peripheral block and /fuzziperipherals dump. Intended for development.");

        glassesEnabled = config.getBoolean(
            "enabled",
            CATEGORY_GLASSES,
            glassesEnabled,
            "Enable the glasses item and glasses surface engine.");
        glassesCrafting = config.getBoolean(
            "crafting",
            CATEGORY_GLASSES,
            glassesCrafting,
            "Enable the Glasses and Wireless Keyboard crafting recipes.");
        glassesBaublesEnabled = config.getBoolean(
            "baublesEnabled",
            CATEGORY_GLASSES,
            glassesBaublesEnabled,
            "Enable the dedicated Baubles glasses slot when Baubles Expanded is installed.");
        glassesBaublesOnly = config.getBoolean(
            "baublesOnly",
            CATEGORY_GLASSES,
            glassesBaublesOnly,
            "Require the Baubles glasses slot when Baubles Expanded is installed; stop using the helmet fallback.");
        glassesDebugHostEnabled = config.getBoolean(
            "debugHost",
            CATEGORY_GLASSES,
            glassesDebugHostEnabled,
            "Enable the hidden glasses debug host block. Development only; it has no recipe or creative-tab entry.");
        glassesWidgetsEnabled = config.getBoolean(
            "widgetsEnabled",
            CATEGORY_GLASSES_WIDGETS,
            glassesWidgetsEnabled,
            "Enable interactive glasses widgets (buttons, text fields, focus and widget events). Enabled by default.");
        glassesWorldEnabled = config.getBoolean(
            "worldEnabled",
            CATEGORY_GLASSES_WORLD,
            glassesWorldEnabled,
            "Enable world-space glasses objects and rendering. Enabled by default.");
        glassesMaxObjects = config.getInt(
            "maxObjects",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxObjects,
            1,
            4096,
            "Maximum drawable objects per glasses surface.");
        glassesMaxGroupDepth = config.getInt(
            "maxGroupDepth",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxGroupDepth,
            1,
            32,
            "Maximum glasses group nesting depth, counting a root group as one level.");
        glassesMaxGroups = config.getInt(
            "maxGroups",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxGroups,
            0,
            4096,
            "Maximum group and frame objects per glasses surface.");
        glassesMaxChildrenPerGroup = config.getInt(
            "maxChildrenPerGroup",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxChildrenPerGroup,
            0,
            4096,
            "Maximum direct children per glasses group.");
        glassesMaxId = config.getInt(
            "maxId",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxId,
            1,
            Integer.MAX_VALUE,
            "Maximum automatic or explicit glasses object id.");
        glassesMaxRelativeDimension = config.getInt(
            "maxRelativeDimension",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxRelativeDimension,
            1,
            65536,
            "Maximum virtual canvas width or height used by relative coordinates.");
        glassesMaxComposedCoordinate = config.getInt(
            "maxComposedCoordinate",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxComposedCoordinate,
            1,
            65536,
            "Maximum absolute X, Y, width or height after composition.");
        glassesMaxTextLength = config.getInt(
            "maxTextLength",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxTextLength,
            1,
            4096,
            "Maximum text length for a glasses text object.");
        glassesMaxLines = config.getInt(
            "maxLines",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxLines,
            0,
            4096,
            "Maximum line objects per glasses surface.");
        glassesMaxItemIcons = config.getInt(
            "maxItemIcons",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxItemIcons,
            0,
            4096,
            "Maximum item-icon objects per glasses surface.");
        glassesMaxPolygonPoints = config.getInt(
            "maxPolygonPoints",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxPolygonPoints,
            3,
            4096,
            "Maximum points per polygon or line strip.");
        glassesMaxFluidIcons = config.getInt(
            "maxFluidIcons",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxFluidIcons,
            0,
            4096,
            "Maximum fluid icons per surface.");
        glassesMaxTextureObjects = config.getInt(
            "maxTextureObjects",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxTextureObjects,
            0,
            4096,
            "Maximum texture drawables per glasses surface.");
        glassesMaxTexturePathLength = config.getInt(
            "maxTexturePathLength",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxTexturePathLength,
            16,
            1024,
            "Maximum length of a texture ResourceLocation.");
        glassesMaxTextureSize = config.getInt(
            "maxTextureSize",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxTextureSize,
            1,
            4096,
            "Maximum width or height of a texture drawable.");
        glassesTextureNamespaces = config.getString(
            "textureNamespaces",
            CATEGORY_GLASSES_SURFACES,
            glassesTextureNamespaces,
            "Comma-separated allowlist of ResourceLocation namespaces accepted for texture drawables.");
        glassesSnapshotChunkBytes = config.getInt(
            "snapshotChunkBytes",
            CATEGORY_GLASSES_SURFACES,
            glassesSnapshotChunkBytes,
            1024,
            32768,
            "Maximum payload bytes per glasses snapshot chunk.");
        glassesMaxSnapshotChunks = config.getInt(
            "maxSnapshotChunks",
            CATEGORY_GLASSES_SURFACES,
            glassesMaxSnapshotChunks,
            1,
            1024,
            "Maximum number of chunks accepted for one glasses snapshot.");
        glassesMaxMessages = config.getInt(
            "maxMessages",
            CATEGORY_GLASSES_HUD,
            glassesMaxMessages,
            1,
            256,
            "Maximum number of queued passive HUD messages per glasses host.");
        glassesMaxMessageLength = config.getInt(
            "maxMessageLength",
            CATEGORY_GLASSES_HUD,
            glassesMaxMessageLength,
            1,
            1024,
            "Maximum characters per passive HUD message.");
        glassesMaxMessageBytes = config.getInt(
            "maxMessageBytes",
            CATEGORY_GLASSES_HUD,
            glassesMaxMessageBytes,
            256,
            65536,
            "Maximum UTF-8 payload bytes in one passive HUD message snapshot.");
        glassesMaxWidgets = config.getInt(
            "maxWidgets",
            CATEGORY_GLASSES_WIDGETS,
            glassesMaxWidgets,
            0,
            4096,
            "Maximum interactive widget objects (buttons and text fields) per glasses surface.");
        glassesMaxWidgetLabelLength = config.getInt(
            "maxWidgetLabelLength",
            CATEGORY_GLASSES_WIDGETS,
            glassesMaxWidgetLabelLength,
            1,
            4096,
            "Maximum Unicode code points in a button label.");
        glassesMaxWidgetTextLength = config.getInt(
            "maxWidgetTextLength",
            CATEGORY_GLASSES_WIDGETS,
            glassesMaxWidgetTextLength,
            1,
            4096,
            "Maximum Unicode code points in a text field or widget input payload.");
        glassesMaxWidgetInputsPerSecond = config.getInt(
            "maxWidgetInputsPerSecond",
            CATEGORY_GLASSES_WIDGETS,
            glassesMaxWidgetInputsPerSecond,
            1,
            1024,
            "Maximum widget input actions accepted per player per second.");
        glassesMaxWidgetInputBytes = config.getInt(
            "maxWidgetInputBytes",
            CATEGORY_GLASSES_WIDGETS,
            glassesMaxWidgetInputBytes,
            16,
            65536,
            "Maximum UTF-8 bytes in one widget input or state text payload.");
        glassesMaxWorldObjects = config.getInt(
            "maxWorldObjects",
            CATEGORY_GLASSES_WORLD,
            glassesMaxWorldObjects,
            0,
            4096,
            "Maximum world-space objects per glasses surface.");
        glassesMaxWorldDepth = config.getInt(
            "maxWorldDepth",
            CATEGORY_GLASSES_WORLD,
            glassesMaxWorldDepth,
            1,
            32,
            "Maximum world-space object hierarchy depth, counting a root or anchor as one level.");
        glassesMaxWorldExtent = config.getInt(
            "maxWorldExtent",
            CATEGORY_GLASSES_WORLD,
            glassesMaxWorldExtent,
            1,
            65536,
            "Maximum local world coordinate, endpoint or drawable size in blocks.");
        glassesMaxWorldFrameSize = config.getInt(
            "maxWorldFrameSize",
            CATEGORY_GLASSES_WORLD,
            glassesMaxWorldFrameSize,
            1,
            4096,
            "Maximum world frame width or height in pixels.");
        glassesWorldMaxRange = config.getInt(
            "worldMaxRange",
            CATEGORY_GLASSES_WORLD,
            glassesWorldMaxRange,
            1,
            65536,
            "Maximum render range in blocks for world-space glasses objects.");
        glassesWorldFade = config.getInt(
            "worldFade",
            CATEGORY_GLASSES_WORLD,
            glassesWorldFade,
            0,
            65536,
            "Distance in blocks over which distant world-space glasses objects fade out.");
        glassesWorldDefaultInterpolationTicks = config.getInt(
            "worldDefaultInterpolationTicks",
            CATEGORY_GLASSES_WORLD,
            glassesWorldDefaultInterpolationTicks,
            0,
            200,
            "Default interpolation window in ticks for world-space glasses objects.");
        glassesMaxWorldInterpolationTicks = config.getInt(
            "maxWorldInterpolationTicks",
            CATEGORY_GLASSES_WORLD,
            glassesMaxWorldInterpolationTicks,
            0,
            200,
            "Maximum interpolation window in ticks accepted for a world-space glasses object.");
        glassesInputEventsPerTick = config.getInt(
            "inputEventsPerTick",
            CATEGORY_GLASSES_CAPTURE,
            glassesInputEventsPerTick,
            1,
            1024,
            "Reserved for future glasses keyboard capture; maximum input events processed per tick.");
        glassesDragEventsPerSecond = config.getInt(
            "dragEventsPerSecond",
            CATEGORY_GLASSES_CAPTURE,
            glassesDragEventsPerSecond,
            1,
            256,
            "Reserved for future glasses keyboard capture; maximum drag events per second.");
        glassesMaxResolutionRepliesPerSecond = config.getInt(
            "maxResolutionRepliesPerSecond",
            CATEGORY_GLASSES_HUD,
            glassesMaxResolutionRepliesPerSecond,
            1,
            64,
            "Maximum client resolution replies accepted per player per second.");
        glassesMaxResolution = config.getInt(
            "maxResolution",
            CATEGORY_GLASSES_HUD,
            glassesMaxResolution,
            1,
            32768,
            "Maximum accepted glasses HUD width or height.");
        glassesResolutionTimeoutMillis = config.getInt(
            "resolutionTimeoutMillis",
            CATEGORY_GLASSES_HUD,
            glassesResolutionTimeoutMillis,
            100,
            60000,
            "Maximum age of a solicited resolution request before its reply is stale.");
        neuralEnabled = config.getBoolean(
            "enabled",
            CATEGORY_NEURAL,
            neuralEnabled,
            "Enable the item-hosted neural interface computer and Brain bauble. Owner-only and player-only in v1.");
        neuralCrafting = config.getBoolean(
            "crafting",
            CATEGORY_NEURAL,
            neuralCrafting,
            "Enable the Neural Interface crafting recipe when the neural module is enabled.");
        neuralDebugHotkeyEnabled = config.getBoolean(
            "debugHotkeyEnabled",
            CATEGORY_NEURAL,
            neuralDebugHotkeyEnabled,
            "Enable the initial debug hotkey that opens the neural computer terminal. Later terminal-opening paths are deferred.");
        neuralDebugConnectorEnabled = config.getBoolean(
            "debugConnectorEnabled",
            CATEGORY_NEURAL,
            neuralDebugConnectorEnabled,
            "DEBUGGING ONLY: enable the temporary Neural Debug Connector item and its local 8-block mob terminal opener (opt-in, default false). Disable for normal play.");
        neuralOpenRequestsPerSecond = config.getInt(
            "openRequestsPerSecond",
            CATEGORY_NEURAL,
            neuralOpenRequestsPerSecond,
            1,
            10,
            "Maximum neural terminal-open requests accepted per player per second. Bounded server rate limit.");
        neuralAuditLog = config.getBoolean(
            "auditLog",
            CATEGORY_NEURAL,
            neuralAuditLog,
            "Log neural owner claims, activation/removal, duplicate/denial and binding lifecycle events (disabled by default; rate-limited).");
        neuralMaxModules = config.getInt(
            "maxModules",
            CATEGORY_NEURAL_MODULES,
            neuralMaxModules,
            1,
            32,
            "Maximum installed neural module slots stored on one neural interface item (1-32).");
        neuralMaxModuleDataBytes = config.getInt(
            "maxModuleDataBytes",
            CATEGORY_NEURAL_MODULES,
            neuralMaxModuleDataBytes,
            256,
            65536,
            "Maximum serialized NBT bytes of bounded data stored for one neural module (256-65536).");
        neuralModuleAllowlist = normalizeConfigIds(
            config.getStringList(
                "moduleAllowlist",
                CATEGORY_NEURAL_MODULES,
                neuralModuleAllowlist,
                "Exact stable namespaced neural module IDs allowed when this list is nonempty. Empty allows every registered module."));
        neuralModuleDenylist = normalizeConfigIds(
            config.getStringList(
                "moduleDenylist",
                CATEGORY_NEURAL_MODULES,
                neuralModuleDenylist,
                "Exact stable namespaced neural module IDs always denied. The denylist wins over the allowlist."));
        neuralRackSlots = config.getInt(
            "rackSlots",
            CATEGORY_NEURAL_MODULES,
            neuralRackSlots,
            1,
            6,
            "Maximum peripheral hardware slots stored in one Neural Peripheral Bay module (1-6).");
        neuralLinkEnabled = config.getBoolean(
            "linkEnabled",
            CATEGORY_NEURAL_LINK,
            neuralLinkEnabled,
            "Opt-out master gate for physical Neural Link modules, pairing and remote mobile-host terminal links. Set false to disable them with a clear denial.");
        neuralLinkMaxEndpoints = config.getInt(
            "linkMaxEndpoints",
            CATEGORY_NEURAL_LINK,
            neuralLinkMaxEndpoints,
            1,
            32,
            "Maximum stored neural link endpoints per controller module (1-32).");
        neuralLinkPairRange = config.getFloat(
            "linkPairRange",
            CATEGORY_NEURAL_LINK,
            neuralLinkPairRange,
            1.0F,
            32.0F,
            "Maximum controller-to-endpoint pairing range in blocks (1.0-32.0).");
        neuralControlEnabled = config.getBoolean(
            "controlEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlEnabled,
            "Opt-out master gate for the player and mob-host Neural Control module. Requires an installed Neural Control Chip module item and is enabled by default; set false to disable the module.");
        neuralControlMaxActionsPerSecond = config.getInt(
            "controlMaxActionsPerSecond",
            CATEGORY_NEURAL_CONTROL,
            neuralControlMaxActionsPerSecond,
            1,
            20,
            "Maximum successful neural control actions per activation in one 20-tick window (1-20).");
        neuralControlActionCooldownTicks = config.getInt(
            "controlActionCooldownTicks",
            CATEGORY_NEURAL_CONTROL,
            neuralControlActionCooldownTicks,
            0,
            40,
            "Minimum ticks between successful neural control actions (0-40).");
        neuralControlLookMaxPitch = config.getInt(
            "controlLookMaxPitch",
            CATEGORY_NEURAL_CONTROL,
            neuralControlLookMaxPitch,
            10,
            90,
            "Maximum absolute pitch in degrees accepted by neural control look and launch (10-90).");
        neuralControlLaunchMaxPower = config.getFloat(
            "controlLaunchMaxPower",
            CATEGORY_NEURAL_CONTROL,
            neuralControlLaunchMaxPower,
            0.1F,
            4.0F,
            "Maximum neural control launch power (0.1-4.0).");
        neuralControlWalkRange = config.getFloat(
            "controlWalkRange",
            CATEGORY_NEURAL_CONTROL,
            neuralControlWalkRange,
            1.0F,
            32.0F,
            "Maximum horizontal neural control walk vector magnitude (1.0-32.0).");
        neuralControlWalkMaxSpeed = config.getFloat(
            "controlWalkMaxSpeed",
            CATEGORY_NEURAL_CONTROL,
            neuralControlWalkMaxSpeed,
            0.1F,
            4.0F,
            "Maximum horizontal neural control walk speed (0.1-4.0).");
        neuralControlUseMaxDuration = config.getInt(
            "controlUseMaxDuration",
            CATEGORY_NEURAL_CONTROL,
            neuralControlUseMaxDuration,
            1,
            1200,
            "Maximum item use duration in ticks accepted by neural control use (1-1200).");
        neuralControlDiggingEnabled = config.getBoolean(
            "controlDiggingEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlDiggingEnabled,
            "Opt-out gate for real neural control block digging (enabled by default). Set false to disable dig with a clear error.");
        neuralControlDigMaxDuration = config.getInt(
            "controlDigMaxDuration",
            CATEGORY_NEURAL_CONTROL,
            neuralControlDigMaxDuration,
            1,
            1200,
            "Maximum dig duration in ticks accepted by neural control dig (1-1200).");
        neuralControlMobUseEnabled = config.getBoolean(
            "controlMobUseEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlMobUseEnabled,
            "Opt-out gate for real neural control mob use capability interactions (enabled by default). Set false to disable mob use.");
        neuralControlMovementControlEnabled = config.getBoolean(
            "controlMovementControlEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlMovementControlEnabled,
            "Opt-out gate for K5b neural control movement and steering actions (enabled by default). Set false to disable stop/jump/lookAt/follow/guard/sneak/sprint/mount/dismount.");
        neuralControlCombatControlEnabled = config.getBoolean(
            "controlCombatControlEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlCombatControlEnabled,
            "Opt-out gate for K5b neural control combat actions (enabled by default). Set false to disable attack/ignite/extinguish.");
        neuralControlCapabilitiesEnabled = config.getBoolean(
            "controlCapabilitiesEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlCapabilitiesEnabled,
            "Opt-out gate for K5b neural control mob capability actions (enabled by default). Set false to disable sit/love/endLove/setBaby/grow/shear/setAngry/setPowered/setPersistent.");
        neuralControlVitalsEnabled = config.getBoolean(
            "controlVitalsEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlVitalsEnabled,
            "Opt-out gate for K5b self-only neural control damage/heal actions (enabled by default). Set false to disable damage/heal.");
        neuralControlVitalsMaxAmount = config.getFloat(
            "controlVitalsMaxAmount",
            CATEGORY_NEURAL_CONTROL,
            neuralControlVitalsMaxAmount,
            1.0F,
            100.0F,
            "Maximum neural control damage/heal amount per action (1.0-100.0).");
        neuralControlFollowMaxDistance = config.getFloat(
            "controlFollowMaxDistance",
            CATEGORY_NEURAL_CONTROL,
            neuralControlFollowMaxDistance,
            1.0F,
            64.0F,
            "Maximum neural control follow distance in blocks (1.0-64.0).");
        neuralControlGuardMaxRadius = config.getFloat(
            "controlGuardMaxRadius",
            CATEGORY_NEURAL_CONTROL,
            neuralControlGuardMaxRadius,
            1.0F,
            64.0F,
            "Maximum neural control guard radius in blocks (1.0-64.0).");
        neuralControlSwingAttackEnabled = config.getBoolean(
            "controlSwingAttackEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlSwingAttackEnabled,
            "Opt-out gate for real neural control swing entity attacks (enabled by default). Set false for animation-only swing.");
        neuralControlUseWorldInteractionEnabled = config.getBoolean(
            "controlUseWorldInteractionEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlUseWorldInteractionEnabled,
            "Opt-out gate for real player-host neural control use world interaction (enabled by default). Set false for animation-only use.");
        neuralControlTeleportEnabled = config.getBoolean(
            "controlTeleportEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlTeleportEnabled,
            "Opt-out gate for neural control teleport advanced action (enabled by default).");
        neuralControlTeleportRange = config.getFloat(
            "controlTeleportRange",
            CATEGORY_NEURAL_CONTROL,
            neuralControlTeleportRange,
            1.0F,
            32.0F,
            "Maximum absolute per-axis neural control teleport offset in blocks (1.0-32.0).");
        neuralControlExplodeEnabled = config.getBoolean(
            "controlExplodeEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlExplodeEnabled,
            "Opt-out gate for neural control creeper explosion advanced action (enabled by default).");
        neuralControlShootEnabled = config.getBoolean(
            "controlShootEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlShootEnabled,
            "Opt-out gate for host-specific neural control shoot advanced actions (enabled by default).");
        neuralControlShootMaxPotency = config.getFloat(
            "controlShootMaxPotency",
            CATEGORY_NEURAL_CONTROL,
            neuralControlShootMaxPotency,
            0.1F,
            4.0F,
            "Maximum neural control shoot potency for skeleton and witch hosts (0.1-4.0).");
        neuralControlPropelEnabled = config.getBoolean(
            "controlPropelEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlPropelEnabled,
            "Opt-out gate for neural control minecart propel advanced action (enabled by default).");
        neuralControlPropelMax = config.getFloat(
            "controlPropelMax",
            CATEGORY_NEURAL_CONTROL,
            neuralControlPropelMax,
            0.1F,
            10.0F,
            "Maximum absolute neural control minecart propel value (0.1-10.0).");
        neuralControlTargetingEnabled = config.getBoolean(
            "controlTargetingEnabled",
            CATEGORY_NEURAL_CONTROL,
            neuralControlTargetingEnabled,
            "Opt-out gate for neural control targeting, navigation, turn and jump advanced actions (enabled by default).");
        neuralControlTargetRange = config.getFloat(
            "controlTargetRange",
            CATEGORY_NEURAL_CONTROL,
            neuralControlTargetRange,
            1.0F,
            64.0F,
            "Maximum neural control targeting and relative movement target range in blocks (1.0-64.0).");
        commandsRequireOp = config.getBoolean(
            "commandsRequireOp",
            CATEGORY_DEBUG,
            commandsRequireOp,
            "Require permission level 2 for /fuzziperipherals dump and docs.");
        posteaMigrationEnabled = config.getBoolean(
            "postea",
            CATEGORY_MIGRATION,
            posteaMigrationEnabled,
            "Register optional legacy-world mappings and transformers when Postea is installed. Unmappable data is always preserved.");
        posteaMigrationVerboseLog = config.getBoolean(
            "verbose",
            CATEGORY_MIGRATION,
            posteaMigrationVerboseLog,
            "Log every legacy mapping and skipped legacy mapping at INFO.");

        // The game-test harness needs the debug block without editing the config of a reused dev world.
        if (Boolean.getBoolean("fuzziperipherals.debug")) {
            debugEnabled = true;
            glassesDebugHostEnabled = true;
            glassesWidgetsEnabled = true;
            glassesWorldEnabled = true;
            neuralEnabled = true;
            neuralDebugConnectorEnabled = true;
        }

        if (config.hasChanged()) {
            config.save();
        }
    }

    /** Trimmed, duplicate-free, non-blank exact module ID list; null entries are ignored. */
    static String[] normalizeConfigIds(String[] values) {
        if (values == null || values.length == 0) {
            return new String[0];
        }
        java.util.LinkedHashSet<String> normalized = new java.util.LinkedHashSet<>();
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String trimmed = value.trim();
            if (!trimmed.isEmpty()) {
                normalized.add(trimmed);
            }
        }
        return normalized.toArray(new String[0]);
    }

    /** Re-read the file after the Forge config GUI saves its entries. */
    public static void reloadFromDisk() {
        if (configuration == null) {
            return;
        }
        java.io.File file = configuration.getConfigFile();
        if (file != null) {
            synchronizeConfiguration(file);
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
