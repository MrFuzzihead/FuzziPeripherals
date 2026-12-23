package com.mrfuzzihead.fuzziperipherals;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;

import org.junit.jupiter.api.Test;

/** Ensures every integration config category and toggle in {@link Config} is registered and round-trips. */
class IntegrationConfigTest {

    private static final List<Toggle> TOGGLES = Arrays.asList(
        new Toggle(Config.CATEGORY_IC2, "enabled", "ic2Enabled"),
        new Toggle(Config.CATEGORY_IC2, "machines", "ic2Machines"),
        new Toggle(Config.CATEGORY_IC2, "reactor", "ic2Reactor"),
        new Toggle(Config.CATEGORY_IC2, "crops", "ic2Crops"),
        new Toggle(Config.CATEGORY_IC2, "heat_kinetic", "ic2HeatKinetic"),
        new Toggle(Config.CATEGORY_IC2, "item_metadata", "ic2ItemMetadata"),
        new Toggle(Config.CATEGORY_BUILDCRAFT, "enabled", "buildcraftEnabled"),
        new Toggle(Config.CATEGORY_BUILDCRAFT, "pipes", "buildcraftPipes"),
        new Toggle(Config.CATEGORY_BUILDCRAFT, "machines", "buildcraftMachines"),
        new Toggle(Config.CATEGORY_BUILDCRAFT, "facades", "buildcraftFacades"),
        new Toggle(Config.CATEGORY_BUILDCRAFT, "robots", "buildcraftRobots"),
        new Toggle(Config.CATEGORY_COFH, "enabled", "cofhEnabled"),
        new Toggle(Config.CATEGORY_COFH, "inventory", "cofhInventory"),
        new Toggle(Config.CATEGORY_COFH, "tile", "cofhTile"),
        new Toggle(Config.CATEGORY_COFH, "transport", "cofhTransport"),
        new Toggle(Config.CATEGORY_COFH, "items", "cofhItems"),
        new Toggle(Config.CATEGORY_THERMAL_EXPANSION, "enabled", "thermalExpansionEnabled"),
        new Toggle(Config.CATEGORY_THERMAL_EXPANSION, "machines", "thermalExpansionMachines"),
        new Toggle(Config.CATEGORY_THERMAL_EXPANSION, "tesseract", "thermalExpansionTesseract"),
        new Toggle(Config.CATEGORY_THERMAL_EXPANSION, "storage", "thermalExpansionStorage"),
        new Toggle(Config.CATEGORY_THERMAL_EXPANSION, "light", "thermalExpansionLight"),
        new Toggle(Config.CATEGORY_THERMAL_DYNAMICS, "enabled", "thermalDynamicsEnabled"),
        new Toggle(Config.CATEGORY_THERMAL_DYNAMICS, "ducts", "thermalDynamicsDucts"),
        new Toggle(Config.CATEGORY_THERMAL_DYNAMICS, "attachments", "thermalDynamicsAttachments"),
        new Toggle(Config.CATEGORY_ENDER_STORAGE, "enabled", "enderStorageEnabled"),
        new Toggle(Config.CATEGORY_TINKERS_MECHWORKS, "enabled", "tinkersMechworksEnabled"),
        new Toggle(Config.CATEGORY_MFR, "enabled", "mfrEnabled"),
        new Toggle(Config.CATEGORY_MYSTCRAFT, "enabled", "mystcraftEnabled"),
        new Toggle(Config.CATEGORY_COMPUTERCRAFT, "metadata", "computercraftMetadata"));

    @Test
    void everyCategoryConstantAndIntegrationToggleIsRegisteredAndRoundTrips() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-integrations-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-integration-config-");
        minecraftHomeField.set(null, tempDir.toFile());
        boolean[] originals = new boolean[TOGGLES.size()];
        try {
            for (int i = 0; i < TOGGLES.size(); i++) {
                originals[i] = Config.class.getField(TOGGLES.get(i).field)
                    .getBoolean(null);
            }
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);

            for (Field field : Config.class.getFields()) {
                if (!field.getName()
                    .startsWith("CATEGORY_") || field.getType() != String.class) {
                    continue;
                }
                String categoryName = (String) field.get(null);
                assertTrue(
                    configuration.getCategoryNames()
                        .contains(categoryName),
                    "missing config category " + categoryName);
            }

            for (Toggle toggle : TOGGLES) {
                ConfigCategory category = configuration.getCategory(toggle.category);
                assertNotNull(category.get(toggle.key), "missing " + toggle.category + "." + toggle.key);
                assertNotNull(category.get(toggle.key).comment);
                assertFalse(
                    category.get(toggle.key).comment.trim()
                        .isEmpty());
                assertTrue(
                    category.get(toggle.key)
                        .getBoolean(true),
                    toggle.category + "." + toggle.key + " should default true");
                assertTrue(
                    Config.class.getField(toggle.field)
                        .getBoolean(null));
                category.get(toggle.key)
                    .setValue("false");
            }
            configuration.save();

            Config.synchronizeConfiguration(file.toFile());
            for (Toggle toggle : TOGGLES) {
                assertFalse(
                    Config.class.getField(toggle.field)
                        .getBoolean(null),
                    toggle.category + "." + toggle.key + " should round-trip false");
            }

            for (Toggle toggle : TOGGLES) {
                Config.getConfiguration()
                    .getCategory(toggle.category)
                    .get(toggle.key)
                    .setValue("true");
            }
            Config.getConfiguration()
                .save();
            Config.synchronizeConfiguration(file.toFile());
            for (Toggle toggle : TOGGLES) {
                assertTrue(
                    Config.class.getField(toggle.field)
                        .getBoolean(null),
                    toggle.category + "." + toggle.key + " should round-trip true");
            }
        } finally {
            for (int i = 0; i < TOGGLES.size(); i++) {
                Config.class.getField(TOGGLES.get(i).field)
                    .setBoolean(null, originals[i]);
            }
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            new File(tempDir.toFile(), "config").delete();
        }
    }

    private static final class Toggle {

        final String category;
        final String key;
        final String field;

        Toggle(String category, String key, String field) {
            this.category = category;
            this.key = key;
            this.field = field;
        }
    }
}
