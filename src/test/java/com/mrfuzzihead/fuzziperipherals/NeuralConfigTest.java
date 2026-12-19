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
        assertNotNull(Config.neuralModuleAllowlist);
        assertNotNull(Config.neuralModuleDenylist);
        assertEquals(0, Config.neuralModuleAllowlist.length);
        assertEquals(0, Config.neuralModuleDenylist.length);
        assertFalse(Config.neuralKineticEnabled, "kinetic module defaults off");
        assertEquals(4, Config.neuralKineticMaxActionsPerSecond);
        assertTrue(Config.neuralKineticMaxActionsPerSecond >= 1 && Config.neuralKineticMaxActionsPerSecond <= 20);
        assertEquals(2, Config.neuralKineticActionCooldownTicks);
        assertTrue(Config.neuralKineticActionCooldownTicks >= 0 && Config.neuralKineticActionCooldownTicks <= 40);
        assertEquals(90, Config.neuralKineticLookMaxPitch);
        assertTrue(Config.neuralKineticLookMaxPitch >= 10 && Config.neuralKineticLookMaxPitch <= 90);
        assertEquals(1.0F, Config.neuralKineticLaunchMaxPower, 0.0F);
        assertTrue(Config.neuralKineticLaunchMaxPower >= 0.1F && Config.neuralKineticLaunchMaxPower <= 4.0F);
        assertEquals(8.0F, Config.neuralKineticWalkRange, 0.0F);
        assertTrue(Config.neuralKineticWalkRange >= 1.0F && Config.neuralKineticWalkRange <= 32.0F);
        assertEquals(1.0F, Config.neuralKineticWalkMaxSpeed, 0.0F);
        assertTrue(Config.neuralKineticWalkMaxSpeed >= 0.1F && Config.neuralKineticWalkMaxSpeed <= 4.0F);
        assertEquals(200, Config.neuralKineticUseMaxDuration);
        assertTrue(Config.neuralKineticUseMaxDuration >= 1 && Config.neuralKineticUseMaxDuration <= 1200);
    }

    @Test
    void configIdNormalizationIgnoresNullBlankAndDuplicates() {
        assertArrayEquals(new String[0], Config.normalizeConfigIds(null));
        assertArrayEquals(new String[0], Config.normalizeConfigIds(new String[] { null, "", "   " }));
        assertArrayEquals(
            new String[] { "fuzziperipherals:kinetic", "test:module" },
            Config.normalizeConfigIds(
                new String[] { " fuzziperipherals:kinetic ", null, "", "test:module", "fuzziperipherals:kinetic" }));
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
        int oldRate = Config.neuralOpenRequestsPerSecond;
        boolean oldAudit = Config.neuralAuditLog;
        int oldMaxModules = Config.neuralMaxModules;
        int oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        int oldRackSlots = Config.neuralRackSlots;
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;
        boolean oldKineticEnabled = Config.neuralKineticEnabled;
        int oldMaxActions = Config.neuralKineticMaxActionsPerSecond;
        int oldCooldown = Config.neuralKineticActionCooldownTicks;
        int oldLookPitch = Config.neuralKineticLookMaxPitch;
        float oldLaunchPower = Config.neuralKineticLaunchMaxPower;
        float oldWalkRange = Config.neuralKineticWalkRange;
        float oldWalkSpeed = Config.neuralKineticWalkMaxSpeed;
        int oldUseDuration = Config.neuralKineticUseMaxDuration;
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_NEURAL));
            ConfigCategory category = configuration.getCategory(Config.CATEGORY_NEURAL);
            for (String key : new String[] { "enabled", "crafting", "debugHotkeyEnabled", "openRequestsPerSecond",
                "auditLog", "maxModules", "maxModuleDataBytes", "rackSlots", "moduleAllowlist", "moduleDenylist",
                "kineticEnabled", "kineticMaxActionsPerSecond", "kineticActionCooldownTicks", "kineticLookMaxPitch",
                "kineticLaunchMaxPower", "kineticWalkRange", "kineticWalkMaxSpeed", "kineticUseMaxDuration" }) {
                assertNotNull(category.get(key), "missing neural config key " + key);
                assertNotNull(category.get(key).comment);
                assertFalse(
                    category.get(key).comment.trim()
                        .isEmpty());
            }
            assertEquals(
                "1",
                category.get("openRequestsPerSecond")
                    .getMinValue());
            assertEquals(
                "10",
                category.get("openRequestsPerSecond")
                    .getMaxValue());
            assertEquals(
                "1",
                category.get("maxModules")
                    .getMinValue());
            assertEquals(
                "32",
                category.get("maxModules")
                    .getMaxValue());
            assertEquals(
                "256",
                category.get("maxModuleDataBytes")
                    .getMinValue());
            assertEquals(
                "65536",
                category.get("maxModuleDataBytes")
                    .getMaxValue());
            assertRange(category, "rackSlots", "1", "6");
            assertRange(category, "kineticMaxActionsPerSecond", "1", "20");
            assertRange(category, "kineticActionCooldownTicks", "0", "40");
            assertRange(category, "kineticLookMaxPitch", "10", "90");
            assertRange(category, "kineticLaunchMaxPower", "0.1", "4.0");
            assertRange(category, "kineticWalkRange", "1.0", "32.0");
            assertRange(category, "kineticWalkMaxSpeed", "0.1", "4.0");
            assertRange(category, "kineticUseMaxDuration", "1", "1200");

            category.get("maxModules")
                .setValue("7");
            category.get("maxModuleDataBytes")
                .setValue("1024");
            category.get("rackSlots")
                .setValue("5");
            category.get("moduleAllowlist")
                .setValues(new String[] { "fuzziperipherals:kinetic", " test:module ", "" });
            category.get("moduleDenylist")
                .setValues(new String[] { "fuzziperipherals:denied" });
            category.get("kineticEnabled")
                .setValue("true");
            category.get("kineticMaxActionsPerSecond")
                .setValue("9");
            category.get("kineticActionCooldownTicks")
                .setValue("7");
            category.get("kineticLookMaxPitch")
                .setValue("45");
            category.get("kineticLaunchMaxPower")
                .setValue("2.5");
            category.get("kineticWalkRange")
                .setValue("12.5");
            category.get("kineticWalkMaxSpeed")
                .setValue("2.5");
            category.get("kineticUseMaxDuration")
                .setValue("600");
            configuration.save();

            Config.neuralMaxModules = 5;
            Config.neuralMaxModuleDataBytes = 4096;
            Config.neuralRackSlots = 3;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];
            Config.neuralKineticEnabled = false;
            Config.neuralKineticMaxActionsPerSecond = 4;
            Config.neuralKineticActionCooldownTicks = 2;
            Config.neuralKineticLookMaxPitch = 90;
            Config.neuralKineticLaunchMaxPower = 1.0F;
            Config.neuralKineticWalkRange = 8.0F;
            Config.neuralKineticWalkMaxSpeed = 1.0F;
            Config.neuralKineticUseMaxDuration = 200;
            Config.synchronizeConfiguration(file.toFile());

            assertEquals(7, Config.neuralMaxModules);
            assertEquals(1024, Config.neuralMaxModuleDataBytes);
            assertEquals(5, Config.neuralRackSlots);
            assertArrayEquals(new String[] { "fuzziperipherals:kinetic", "test:module" }, Config.neuralModuleAllowlist);
            assertArrayEquals(new String[] { "fuzziperipherals:denied" }, Config.neuralModuleDenylist);
            assertTrue(Config.neuralKineticEnabled);
            assertEquals(9, Config.neuralKineticMaxActionsPerSecond);
            assertEquals(7, Config.neuralKineticActionCooldownTicks);
            assertEquals(45, Config.neuralKineticLookMaxPitch);
            assertEquals(2.5F, Config.neuralKineticLaunchMaxPower, 0.0F);
            assertEquals(12.5F, Config.neuralKineticWalkRange, 0.0F);
            assertEquals(2.5F, Config.neuralKineticWalkMaxSpeed, 0.0F);
            assertEquals(600, Config.neuralKineticUseMaxDuration);
        } finally {
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            deleteRecursively(tempDir.toFile());
            Config.neuralEnabled = oldEnabled;
            Config.neuralCrafting = oldCrafting;
            Config.neuralDebugHotkeyEnabled = oldHotkey;
            Config.neuralOpenRequestsPerSecond = oldRate;
            Config.neuralAuditLog = oldAudit;
            Config.neuralMaxModules = oldMaxModules;
            Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
            Config.neuralRackSlots = oldRackSlots;
            Config.neuralModuleAllowlist = oldAllowlist;
            Config.neuralModuleDenylist = oldDenylist;
            Config.neuralKineticEnabled = oldKineticEnabled;
            Config.neuralKineticMaxActionsPerSecond = oldMaxActions;
            Config.neuralKineticActionCooldownTicks = oldCooldown;
            Config.neuralKineticLookMaxPitch = oldLookPitch;
            Config.neuralKineticLaunchMaxPower = oldLaunchPower;
            Config.neuralKineticWalkRange = oldWalkRange;
            Config.neuralKineticWalkMaxSpeed = oldWalkSpeed;
            Config.neuralKineticUseMaxDuration = oldUseDuration;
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
