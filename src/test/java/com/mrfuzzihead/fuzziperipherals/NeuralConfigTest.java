package com.mrfuzzihead.fuzziperipherals;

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

/** N1 config defaults for the neural interface computer module. */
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
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_NEURAL));
            ConfigCategory category = configuration.getCategory(Config.CATEGORY_NEURAL);
            for (String key : new String[] { "enabled", "crafting", "debugHotkeyEnabled", "openRequestsPerSecond",
                "auditLog" }) {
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
        } finally {
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            deleteRecursively(tempDir.toFile());
            Config.neuralEnabled = oldEnabled;
            Config.neuralCrafting = oldCrafting;
            Config.neuralDebugHotkeyEnabled = oldHotkey;
            Config.neuralOpenRequestsPerSecond = oldRate;
            Config.neuralAuditLog = oldAudit;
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
