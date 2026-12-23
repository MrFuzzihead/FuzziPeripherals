package com.mrfuzzihead.fuzziperipherals.compat.postea;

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

import com.mrfuzzihead.fuzziperipherals.Config;

class PosteaMigrationConfigTest {

    @Test
    void migrationDefaultsAreEnabledWithoutVerboseLogging() {
        assertEquals("migration", Config.CATEGORY_MIGRATION);
        assertTrue(Config.posteaMigrationEnabled);
        assertFalse(Config.posteaMigrationVerboseLog);
    }

    @Test
    void migrationCategoryRoundTripsAndHasNoKeepUnmappedToggle() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-migration-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-migration-config-");
        minecraftHomeField.set(null, tempDir.toFile());
        boolean oldEnabled = Config.posteaMigrationEnabled;
        boolean oldVerbose = Config.posteaMigrationVerboseLog;
        try {
            Config.posteaMigrationEnabled = true;
            Config.posteaMigrationVerboseLog = false;
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_MIGRATION));
            ConfigCategory category = configuration.getCategory(Config.CATEGORY_MIGRATION);
            assertNotNull(category.get("postea"));
            assertNotNull(category.get("verbose"));
            assertFalse(
                category.get("postea").comment.trim()
                    .isEmpty());
            assertFalse(
                category.get("verbose").comment.trim()
                    .isEmpty());
            assertTrue(
                category.get("postea")
                    .getBoolean(true));
            assertFalse(
                category.get("verbose")
                    .getBoolean(false));
            assertFalse(category.containsKey("keepUnmapped"), "unmappable data is always preserved");

            category.get("postea")
                .setValue("false");
            category.get("verbose")
                .setValue("true");
            configuration.save();
            Config.synchronizeConfiguration(file.toFile());
            assertFalse(Config.posteaMigrationEnabled);
            assertTrue(Config.posteaMigrationVerboseLog);

            Configuration reloaded = Config.getConfiguration();
            reloaded.getCategory(Config.CATEGORY_MIGRATION)
                .get("postea")
                .setValue("true");
            reloaded.getCategory(Config.CATEGORY_MIGRATION)
                .get("verbose")
                .setValue("false");
            reloaded.save();
            Config.synchronizeConfiguration(file.toFile());
            assertTrue(Config.posteaMigrationEnabled);
            assertFalse(Config.posteaMigrationVerboseLog);
        } finally {
            Config.posteaMigrationEnabled = oldEnabled;
            Config.posteaMigrationVerboseLog = oldVerbose;
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            new File(tempDir.toFile(), "config").delete();
        }
    }
}
