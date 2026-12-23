package com.mrfuzzihead.fuzziperipherals;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;

import org.junit.jupiter.api.Test;

/** N1/K0 config defaults and round-trip for the neural interface computer module. */
class NeuralConfigTest {

    @Test
    void neuralDefaultsAreSafeAndDocumented() {
        assertTrue(Config.neuralEnabled, "neural module defaults on");
        assertTrue(Config.neuralCrafting);
        assertTrue(Config.neuralDebugHotkeyEnabled);
        assertFalse(Config.neuralDebugConnectorEnabled, "debug connector is opt-in off by default");
        assertEquals(2, Config.neuralOpenRequestsPerSecond);
        assertTrue(Config.neuralOpenRequestsPerSecond >= 1 && Config.neuralOpenRequestsPerSecond <= 10);
        assertFalse(Config.neuralAuditLog, "audit logging defaults off");
        assertEquals("neural", Config.CATEGORY_NEURAL);
        assertEquals(5, Config.neuralMaxModules);
        assertTrue(Config.neuralMaxModules >= 1 && Config.neuralMaxModules <= 32);
        assertEquals(4096, Config.neuralMaxModuleDataBytes);
        assertTrue(Config.neuralMaxModuleDataBytes >= 256 && Config.neuralMaxModuleDataBytes <= 65536);
        assertEquals(3, Config.neuralRackSlots);
        assertTrue(Config.neuralRackSlots >= 1 && Config.neuralRackSlots <= 6);
        assertTrue(Config.neuralLinkEnabled, "physical neural link module defaults on (opt-out master gate)");
        assertEquals(8, Config.neuralLinkMaxEndpoints);
        assertTrue(Config.neuralLinkMaxEndpoints >= 1 && Config.neuralLinkMaxEndpoints <= 32);
        assertEquals(8.0F, Config.neuralLinkPairRange, 0.0F);
        assertTrue(Config.neuralLinkPairRange >= 1.0F && Config.neuralLinkPairRange <= 32.0F);
        assertNotNull(Config.neuralModuleAllowlist);
        assertNotNull(Config.neuralModuleDenylist);
        assertEquals(0, Config.neuralModuleAllowlist.length);
        assertEquals(0, Config.neuralModuleDenylist.length);
        assertTrue(Config.neuralControlEnabled, "neural control module defaults on (opt-out master gate)");
        assertEquals(4, Config.neuralControlMaxActionsPerSecond);
        assertTrue(Config.neuralControlMaxActionsPerSecond >= 1 && Config.neuralControlMaxActionsPerSecond <= 20);
        assertEquals(2, Config.neuralControlActionCooldownTicks);
        assertTrue(Config.neuralControlActionCooldownTicks >= 0 && Config.neuralControlActionCooldownTicks <= 40);
        assertEquals(90, Config.neuralControlLookMaxPitch);
        assertTrue(Config.neuralControlLookMaxPitch >= 10 && Config.neuralControlLookMaxPitch <= 90);
        assertEquals(1.0F, Config.neuralControlLaunchMaxPower, 0.0F);
        assertTrue(Config.neuralControlLaunchMaxPower >= 0.1F && Config.neuralControlLaunchMaxPower <= 4.0F);
        assertEquals(8.0F, Config.neuralControlWalkRange, 0.0F);
        assertTrue(Config.neuralControlWalkRange >= 1.0F && Config.neuralControlWalkRange <= 32.0F);
        assertEquals(1.0F, Config.neuralControlWalkMaxSpeed, 0.0F);
        assertTrue(Config.neuralControlWalkMaxSpeed >= 0.1F && Config.neuralControlWalkMaxSpeed <= 4.0F);
        assertEquals(200, Config.neuralControlUseMaxDuration);
        assertTrue(Config.neuralControlUseMaxDuration >= 1 && Config.neuralControlUseMaxDuration <= 1200);
    }

    @Test
    void configIdNormalizationIgnoresNullBlankAndDuplicates() {
        assertArrayEquals(new String[0], Config.normalizeConfigIds(null));
        assertArrayEquals(new String[0], Config.normalizeConfigIds(new String[] { null, "", "   " }));
        assertArrayEquals(
            new String[] { "fuzziperipherals:neural_control", "test:module" },
            Config.normalizeConfigIds(
                new String[] { " fuzziperipherals:neural_control ", null, "", "test:module",
                    "fuzziperipherals:neural_control" }));
    }

    @Test
    void neuralCategoryKeysRoundTripThroughConfigFile() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-neural-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-config-");
        minecraftHomeField.set(null, tempDir.toFile());
        boolean oldEnabled = Config.neuralEnabled;
        boolean oldCrafting = Config.neuralCrafting;
        boolean oldHotkey = Config.neuralDebugHotkeyEnabled;
        boolean oldDebugConnector = Config.neuralDebugConnectorEnabled;
        int oldRate = Config.neuralOpenRequestsPerSecond;
        boolean oldAudit = Config.neuralAuditLog;
        int oldMaxModules = Config.neuralMaxModules;
        int oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        int oldRackSlots = Config.neuralRackSlots;
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;
        boolean oldLinkEnabled = Config.neuralLinkEnabled;
        int oldLinkMaxEndpoints = Config.neuralLinkMaxEndpoints;
        float oldLinkPairRange = Config.neuralLinkPairRange;
        boolean oldKineticEnabled = Config.neuralControlEnabled;
        int oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        int oldCooldown = Config.neuralControlActionCooldownTicks;
        int oldLookPitch = Config.neuralControlLookMaxPitch;
        float oldLaunchPower = Config.neuralControlLaunchMaxPower;
        float oldWalkRange = Config.neuralControlWalkRange;
        float oldWalkSpeed = Config.neuralControlWalkMaxSpeed;
        int oldUseDuration = Config.neuralControlUseMaxDuration;
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_NEURAL));
            ConfigCategory rootCategory = configuration.getCategory(Config.CATEGORY_NEURAL);
            ConfigCategory moduleCategory = configuration.getCategory(Config.CATEGORY_NEURAL_MODULES);
            ConfigCategory linkCategory = configuration.getCategory(Config.CATEGORY_NEURAL_LINK);
            ConfigCategory controlCategory = configuration.getCategory(Config.CATEGORY_NEURAL_CONTROL);
            assertTrue(moduleCategory.isChild());
            assertTrue(linkCategory.isChild());
            assertTrue(controlCategory.isChild());
            for (String key : new String[] { "enabled", "crafting", "debugHotkeyEnabled", "debugConnectorEnabled",
                "openRequestsPerSecond", "auditLog" }) {
                assertNotNull(rootCategory.get(key), "missing neural config key " + key);
                assertNotNull(rootCategory.get(key).comment);
                assertFalse(
                    rootCategory.get(key).comment.trim()
                        .isEmpty());
            }
            for (String key : new String[] { "maxModules", "maxModuleDataBytes", "rackSlots", "moduleAllowlist",
                "moduleDenylist" }) {
                assertNotNull(moduleCategory.get(key), "missing neural.modules config key " + key);
                assertNotNull(moduleCategory.get(key).comment);
                assertFalse(
                    moduleCategory.get(key).comment.trim()
                        .isEmpty());
            }
            for (String key : new String[] { "linkEnabled", "linkMaxEndpoints", "linkPairRange" }) {
                assertNotNull(linkCategory.get(key), "missing neural.link config key " + key);
                assertNotNull(linkCategory.get(key).comment);
                assertFalse(
                    linkCategory.get(key).comment.trim()
                        .isEmpty());
            }
            for (String key : new String[] { "controlEnabled", "controlMaxActionsPerSecond",
                "controlActionCooldownTicks", "controlLookMaxPitch", "controlLaunchMaxPower", "controlWalkRange",
                "controlWalkMaxSpeed", "controlUseMaxDuration" }) {
                assertNotNull(controlCategory.get(key), "missing neural.control config key " + key);
                assertNotNull(controlCategory.get(key).comment);
                assertFalse(
                    controlCategory.get(key).comment.trim()
                        .isEmpty());
            }
            assertTrue(
                rootCategory.get("debugConnectorEnabled").comment.toUpperCase()
                    .contains("DEBUGGING"),
                "debug connector key must be clearly labeled for debugging");
            assertEquals(
                "1",
                rootCategory.get("openRequestsPerSecond")
                    .getMinValue());
            assertEquals(
                "10",
                rootCategory.get("openRequestsPerSecond")
                    .getMaxValue());
            assertEquals(
                "1",
                moduleCategory.get("maxModules")
                    .getMinValue());
            assertEquals(
                "32",
                moduleCategory.get("maxModules")
                    .getMaxValue());
            assertEquals(
                "256",
                moduleCategory.get("maxModuleDataBytes")
                    .getMinValue());
            assertEquals(
                "65536",
                moduleCategory.get("maxModuleDataBytes")
                    .getMaxValue());
            assertRange(moduleCategory, "rackSlots", "1", "6");
            assertRange(linkCategory, "linkMaxEndpoints", "1", "32");
            assertRange(linkCategory, "linkPairRange", "1.0", "32.0");
            assertRange(controlCategory, "controlMaxActionsPerSecond", "1", "20");
            assertRange(controlCategory, "controlActionCooldownTicks", "0", "40");
            assertRange(controlCategory, "controlLookMaxPitch", "10", "90");
            assertRange(controlCategory, "controlLaunchMaxPower", "0.1", "4.0");
            assertRange(controlCategory, "controlWalkRange", "1.0", "32.0");
            assertRange(controlCategory, "controlWalkMaxSpeed", "0.1", "4.0");
            assertRange(controlCategory, "controlUseMaxDuration", "1", "1200");

            rootCategory.get("debugConnectorEnabled")
                .setValue("true");
            moduleCategory.get("maxModules")
                .setValue("7");
            moduleCategory.get("maxModuleDataBytes")
                .setValue("1024");
            moduleCategory.get("rackSlots")
                .setValue("5");
            moduleCategory.get("moduleAllowlist")
                .setValues(new String[] { "fuzziperipherals:neural_control", " test:module ", "" });
            moduleCategory.get("moduleDenylist")
                .setValues(new String[] { "fuzziperipherals:denied" });
            linkCategory.get("linkEnabled")
                .setValue("false");
            linkCategory.get("linkMaxEndpoints")
                .setValue("24");
            linkCategory.get("linkPairRange")
                .setValue("16.5");
            controlCategory.get("controlEnabled")
                .setValue("true");
            controlCategory.get("controlMaxActionsPerSecond")
                .setValue("9");
            controlCategory.get("controlActionCooldownTicks")
                .setValue("7");
            controlCategory.get("controlLookMaxPitch")
                .setValue("45");
            controlCategory.get("controlLaunchMaxPower")
                .setValue("2.5");
            controlCategory.get("controlWalkRange")
                .setValue("12.5");
            controlCategory.get("controlWalkMaxSpeed")
                .setValue("2.5");
            controlCategory.get("controlUseMaxDuration")
                .setValue("600");
            configuration.save();

            Config.neuralMaxModules = 5;
            Config.neuralMaxModuleDataBytes = 4096;
            Config.neuralRackSlots = 3;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];
            Config.neuralLinkEnabled = true;
            Config.neuralLinkMaxEndpoints = 8;
            Config.neuralLinkPairRange = 8.0F;
            Config.neuralDebugConnectorEnabled = false;
            Config.neuralControlEnabled = false;
            Config.neuralControlMaxActionsPerSecond = 4;
            Config.neuralControlActionCooldownTicks = 2;
            Config.neuralControlLookMaxPitch = 90;
            Config.neuralControlLaunchMaxPower = 1.0F;
            Config.neuralControlWalkRange = 8.0F;
            Config.neuralControlWalkMaxSpeed = 1.0F;
            Config.neuralControlUseMaxDuration = 200;
            Config.synchronizeConfiguration(file.toFile());

            assertEquals(7, Config.neuralMaxModules);
            assertEquals(1024, Config.neuralMaxModuleDataBytes);
            assertEquals(5, Config.neuralRackSlots);
            assertArrayEquals(
                new String[] { "fuzziperipherals:neural_control", "test:module" },
                Config.neuralModuleAllowlist);
            assertArrayEquals(new String[] { "fuzziperipherals:denied" }, Config.neuralModuleDenylist);
            assertFalse(Config.neuralLinkEnabled);
            assertEquals(24, Config.neuralLinkMaxEndpoints);
            assertEquals(16.5F, Config.neuralLinkPairRange, 0.0F);
            assertTrue(Config.neuralDebugConnectorEnabled);
            assertTrue(Config.neuralControlEnabled);
            assertEquals(9, Config.neuralControlMaxActionsPerSecond);
            assertEquals(7, Config.neuralControlActionCooldownTicks);
            assertEquals(45, Config.neuralControlLookMaxPitch);
            assertEquals(2.5F, Config.neuralControlLaunchMaxPower, 0.0F);
            assertEquals(12.5F, Config.neuralControlWalkRange, 0.0F);
            assertEquals(2.5F, Config.neuralControlWalkMaxSpeed, 0.0F);
            assertEquals(600, Config.neuralControlUseMaxDuration);
        } finally {
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            deleteRecursively(tempDir.toFile());
            Config.neuralEnabled = oldEnabled;
            Config.neuralCrafting = oldCrafting;
            Config.neuralDebugHotkeyEnabled = oldHotkey;
            Config.neuralDebugConnectorEnabled = oldDebugConnector;
            Config.neuralOpenRequestsPerSecond = oldRate;
            Config.neuralAuditLog = oldAudit;
            Config.neuralMaxModules = oldMaxModules;
            Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
            Config.neuralRackSlots = oldRackSlots;
            Config.neuralModuleAllowlist = oldAllowlist;
            Config.neuralModuleDenylist = oldDenylist;
            Config.neuralLinkEnabled = oldLinkEnabled;
            Config.neuralLinkMaxEndpoints = oldLinkMaxEndpoints;
            Config.neuralLinkPairRange = oldLinkPairRange;
            Config.neuralControlEnabled = oldKineticEnabled;
            Config.neuralControlMaxActionsPerSecond = oldMaxActions;
            Config.neuralControlActionCooldownTicks = oldCooldown;
            Config.neuralControlLookMaxPitch = oldLookPitch;
            Config.neuralControlLaunchMaxPower = oldLaunchPower;
            Config.neuralControlWalkRange = oldWalkRange;
            Config.neuralControlWalkMaxSpeed = oldWalkSpeed;
            Config.neuralControlUseMaxDuration = oldUseDuration;
            Files.deleteIfExists(file);
        }
    }

    private static void assertRange(ConfigCategory category, String key, String min, String max) {
        assertNotNull(category.get(key), "missing neural config key " + key);
        assertEquals(
            Double.parseDouble(min),
            Double.parseDouble(
                category.get(key)
                    .getMinValue()),
            0.000001D);
        assertEquals(
            Double.parseDouble(max),
            Double.parseDouble(
                category.get(key)
                    .getMaxValue()),
            0.000001D);
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }
}
