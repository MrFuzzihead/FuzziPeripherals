package com.mrfuzzihead.fuzziperipherals.content.selector;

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

class ItemSelectorConfigTest {

    @Test
    void enabledDefaultsTrueAndCraftingDefaultsTrue() {
        assertTrue(Config.itemSelectorEnabled);
        assertTrue(Config.itemSelectorCrafting);
    }

    @Test
    void configCategoryContainsBothKeysAndRoundTrips() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-selector-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-selector-config-");
        minecraftHomeField.set(null, tempDir.toFile());
        boolean oldEnabled = Config.itemSelectorEnabled;
        boolean oldCrafting = Config.itemSelectorCrafting;
        try {
            Config.itemSelectorEnabled = true;
            Config.itemSelectorCrafting = true;
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_ITEM_SELECTOR));
            ConfigCategory category = configuration.getCategory(Config.CATEGORY_ITEM_SELECTOR);
            assertNotNull(category.get("enabled"));
            assertNotNull(category.get("crafting"));
            assertFalse(
                category.get("enabled").comment.trim()
                    .isEmpty());
            assertFalse(
                category.get("crafting").comment.trim()
                    .isEmpty());
            assertTrue(
                category.get("enabled")
                    .getBoolean(true));
            assertTrue(
                category.get("crafting")
                    .getBoolean(true));

            category.get("enabled")
                .setValue("false");
            category.get("crafting")
                .setValue("false");
            configuration.save();
            Config.synchronizeConfiguration(file.toFile());
            assertFalse(Config.itemSelectorEnabled);
            assertFalse(Config.itemSelectorCrafting);

            Configuration reloaded = Config.getConfiguration();
            reloaded.getCategory(Config.CATEGORY_ITEM_SELECTOR)
                .get("enabled")
                .setValue("true");
            reloaded.getCategory(Config.CATEGORY_ITEM_SELECTOR)
                .get("crafting")
                .setValue("true");
            reloaded.save();
            Config.synchronizeConfiguration(file.toFile());
            assertTrue(Config.itemSelectorEnabled);
            assertTrue(Config.itemSelectorCrafting);
        } finally {
            Config.itemSelectorEnabled = oldEnabled;
            Config.itemSelectorCrafting = oldCrafting;
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            new File(tempDir.toFile(), "config").delete();
        }
    }
}
