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
        assertNotNull(Config.neuralModuleAllowlist);
        assertNotNull(Config.neuralModuleDenylist);
        assertEquals(0, Config.neuralModuleAllowlist.length);
        assertEquals(0, Config.neuralModuleDenylist.length);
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
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_NEURAL));
            ConfigCategory category = configuration.getCategory(Config.CATEGORY_NEURAL);
            for (String key : new String[] { "enabled", "crafting", "debugHotkeyEnabled", "openRequestsPerSecond",
                "auditLog", "maxModules", "maxModuleDataBytes", "moduleAllowlist", "moduleDenylist" }) {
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

            category.get("maxModules")
                .setValue("7");
            category.get("maxModuleDataBytes")
                .setValue("1024");
            category.get("moduleAllowlist")
                .setValues(new String[] { "fuzziperipherals:kinetic", " test:module ", "" });
            category.get("moduleDenylist")
                .setValues(new String[] { "fuzziperipherals:denied" });
            configuration.save();

            Config.neuralMaxModules = 5;
            Config.neuralMaxModuleDataBytes = 4096;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];
            Config.synchronizeConfiguration(file.toFile());

            assertEquals(7, Config.neuralMaxModules);
            assertEquals(1024, Config.neuralMaxModuleDataBytes);
            assertArrayEquals(new String[] { "fuzziperipherals:kinetic", "test:module" }, Config.neuralModuleAllowlist);
            assertArrayEquals(new String[] { "fuzziperipherals:denied" }, Config.neuralModuleDenylist);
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
            Config.neuralModuleAllowlist = oldAllowlist;
            Config.neuralModuleDenylist = oldDenylist;
            Files.deleteIfExists(file);
        }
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
