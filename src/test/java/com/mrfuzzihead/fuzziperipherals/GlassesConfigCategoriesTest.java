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

/** Verifies the nested glasses config categories stay registered, documented and round-trip through the cfg file. */
class GlassesConfigCategoriesTest {

    @Test
    void glassesSubcategoriesAreNestedAndRoundTrip() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-glasses-categories-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-glasses-config-");
        minecraftHomeField.set(null, tempDir.toFile());
        int oldMaxObjects = Config.glassesMaxObjects;
        int oldMaxWidgets = Config.glassesMaxWidgets;
        int oldMaxWorldObjects = Config.glassesMaxWorldObjects;
        int oldMaxMessages = Config.glassesMaxMessages;
        int oldInputEvents = Config.glassesInputEventsPerTick;
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);

            ConfigCategory root = configuration.getCategory(Config.CATEGORY_GLASSES);
            ConfigCategory surfaces = configuration.getCategory(Config.CATEGORY_GLASSES_SURFACES);
            ConfigCategory widgets = configuration.getCategory(Config.CATEGORY_GLASSES_WIDGETS);
            ConfigCategory world = configuration.getCategory(Config.CATEGORY_GLASSES_WORLD);
            ConfigCategory hud = configuration.getCategory(Config.CATEGORY_GLASSES_HUD);
            ConfigCategory capture = configuration.getCategory(Config.CATEGORY_GLASSES_CAPTURE);
            for (ConfigCategory child : new ConfigCategory[] { surfaces, widgets, world, hud, capture }) {
                assertTrue(child.isChild());
            }

            for (String key : new String[] { "enabled", "crafting", "baublesEnabled", "baublesOnly", "debugHost" }) {
                assertNotNull(root.get(key), "missing glasses key " + key);
            }
            assertFalse(root.containsKey("maxObjects"), "surface limits belong in glasses.surfaces");
            assertFalse(root.containsKey("widgetsEnabled"), "widget limits belong in glasses.widgets");
            assertFalse(root.containsKey("worldEnabled"), "world limits belong in glasses.world");

            assertKeys(
                surfaces,
                "maxObjects",
                "maxGroupDepth",
                "maxGroups",
                "maxChildrenPerGroup",
                "maxId",
                "maxRelativeDimension",
                "maxComposedCoordinate",
                "maxTextLength",
                "maxLines",
                "maxItemIcons",
                "maxPolygonPoints",
                "maxFluidIcons",
                "maxTextureObjects",
                "maxTexturePathLength",
                "maxTextureSize",
                "textureNamespaces",
                "snapshotChunkBytes",
                "maxSnapshotChunks");
            assertKeys(
                widgets,
                "widgetsEnabled",
                "maxWidgets",
                "maxWidgetLabelLength",
                "maxWidgetTextLength",
                "maxWidgetInputsPerSecond",
                "maxWidgetInputBytes");
            assertKeys(
                world,
                "worldEnabled",
                "maxWorldObjects",
                "maxWorldDepth",
                "maxWorldExtent",
                "maxWorldFrameSize",
                "worldMaxRange",
                "worldFade",
                "worldDefaultInterpolationTicks",
                "maxWorldInterpolationTicks");
            assertKeys(
                hud,
                "maxMessages",
                "maxMessageLength",
                "maxMessageBytes",
                "maxResolutionRepliesPerSecond",
                "maxResolution",
                "resolutionTimeoutMillis");
            assertKeys(capture, "inputEventsPerTick", "dragEventsPerSecond");

            surfaces.get("maxObjects")
                .setValue("128");
            widgets.get("maxWidgets")
                .setValue("16");
            world.get("maxWorldObjects")
                .setValue("32");
            hud.get("maxMessages")
                .setValue("8");
            capture.get("inputEventsPerTick")
                .setValue("32");
            configuration.save();

            Config.synchronizeConfiguration(file.toFile());
            assertEquals(128, Config.glassesMaxObjects);
            assertEquals(16, Config.glassesMaxWidgets);
            assertEquals(32, Config.glassesMaxWorldObjects);
            assertEquals(8, Config.glassesMaxMessages);
            assertEquals(32, Config.glassesInputEventsPerTick);
        } finally {
            Config.glassesMaxObjects = oldMaxObjects;
            Config.glassesMaxWidgets = oldMaxWidgets;
            Config.glassesMaxWorldObjects = oldMaxWorldObjects;
            Config.glassesMaxMessages = oldMaxMessages;
            Config.glassesInputEventsPerTick = oldInputEvents;
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            new File(tempDir.toFile(), "config").delete();
            Files.deleteIfExists(file);
        }
    }

    private static void assertKeys(ConfigCategory category, String... keys) {
        for (String key : keys) {
            assertNotNull(category.get(key), "missing " + category.getQualifiedName() + "." + key);
            assertNotNull(category.get(key).comment);
            assertFalse(
                category.get(key).comment.trim()
                    .isEmpty());
        }
    }
}
