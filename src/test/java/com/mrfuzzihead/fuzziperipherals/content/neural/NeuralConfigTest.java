package com.mrfuzzihead.fuzziperipherals.content.neural;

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

/** K4 kinetic config defaults, bounds and round-trip for the neural category. */
class NeuralConfigTest {

    @Test
    void controlK4DefaultsAreOptOutAndWorldInteractionEnabled() {
        assertTrue(Config.neuralControlSwingAttackEnabled, "kinetic swing attack defaults on");
        assertTrue(Config.neuralControlUseWorldInteractionEnabled, "kinetic use world interaction defaults on");
        assertTrue(Config.neuralControlTeleportEnabled, "kinetic teleport defaults on");
        assertEquals(8.0F, Config.neuralControlTeleportRange, 0.0F);
        assertTrue(Config.neuralControlTeleportRange >= 1.0F && Config.neuralControlTeleportRange <= 32.0F);
        assertTrue(Config.neuralControlExplodeEnabled, "kinetic explode defaults on");
        assertTrue(Config.neuralControlShootEnabled, "kinetic shoot defaults on");
        assertEquals(1.0F, Config.neuralControlShootMaxPotency, 0.0F);
        assertTrue(Config.neuralControlShootMaxPotency >= 0.1F && Config.neuralControlShootMaxPotency <= 4.0F);
        assertTrue(Config.neuralControlPropelEnabled, "kinetic propel defaults on");
        assertEquals(2.0F, Config.neuralControlPropelMax, 0.0F);
        assertTrue(Config.neuralControlPropelMax >= 0.1F && Config.neuralControlPropelMax <= 10.0F);
        assertTrue(Config.neuralControlTargetingEnabled, "kinetic targeting defaults on");
        assertEquals(32.0F, Config.neuralControlTargetRange, 0.0F);
        assertTrue(Config.neuralControlTargetRange >= 1.0F && Config.neuralControlTargetRange <= 64.0F);
    }

    @Test
    void controlK5aDefaultsAreOptOut() {
        assertTrue(Config.neuralControlDiggingEnabled, "kinetic digging defaults on");
        assertEquals(200, Config.neuralControlDigMaxDuration);
        assertTrue(Config.neuralControlDigMaxDuration >= 1 && Config.neuralControlDigMaxDuration <= 1200);
        assertTrue(Config.neuralControlMobUseEnabled, "kinetic mob use defaults on");
    }

    @Test
    void controlK5bDefaultsAreOptOut() {
        assertTrue(Config.neuralControlMovementControlEnabled, "kinetic movement control defaults on");
        assertTrue(Config.neuralControlCombatControlEnabled, "kinetic combat control defaults on");
        assertTrue(Config.neuralControlCapabilitiesEnabled, "kinetic capabilities default on");
        assertTrue(Config.neuralControlVitalsEnabled, "kinetic vitals defaults on");
        assertEquals(20.0F, Config.neuralControlVitalsMaxAmount, 0.0F);
        assertTrue(Config.neuralControlVitalsMaxAmount >= 1.0F && Config.neuralControlVitalsMaxAmount <= 100.0F);
        assertEquals(16.0F, Config.neuralControlFollowMaxDistance, 0.0F);
        assertTrue(Config.neuralControlFollowMaxDistance >= 1.0F && Config.neuralControlFollowMaxDistance <= 64.0F);
        assertEquals(32.0F, Config.neuralControlGuardMaxRadius, 0.0F);
        assertTrue(Config.neuralControlGuardMaxRadius >= 1.0F && Config.neuralControlGuardMaxRadius <= 64.0F);
    }

    @Test
    void controlK4CategoryKeysRoundTripThroughConfigFile() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-neural-k3-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-k3-config-");
        minecraftHomeField.set(null, tempDir.toFile());

        boolean oldTeleportEnabled = Config.neuralControlTeleportEnabled;
        float oldTeleportRange = Config.neuralControlTeleportRange;
        boolean oldExplodeEnabled = Config.neuralControlExplodeEnabled;
        boolean oldShootEnabled = Config.neuralControlShootEnabled;
        float oldShootMax = Config.neuralControlShootMaxPotency;
        boolean oldPropelEnabled = Config.neuralControlPropelEnabled;
        float oldPropelMax = Config.neuralControlPropelMax;
        boolean oldTargetingEnabled = Config.neuralControlTargetingEnabled;
        float oldTargetRange = Config.neuralControlTargetRange;
        boolean oldSwingAttackEnabled = Config.neuralControlSwingAttackEnabled;
        boolean oldUseWorldInteractionEnabled = Config.neuralControlUseWorldInteractionEnabled;
        boolean oldDiggingEnabled = Config.neuralControlDiggingEnabled;
        int oldDigMaxDuration = Config.neuralControlDigMaxDuration;
        boolean oldMobUseEnabled = Config.neuralControlMobUseEnabled;
        boolean oldMovementEnabled = Config.neuralControlMovementControlEnabled;
        boolean oldCombatEnabled = Config.neuralControlCombatControlEnabled;
        boolean oldCapabilitiesEnabled = Config.neuralControlCapabilitiesEnabled;
        boolean oldVitalsEnabled = Config.neuralControlVitalsEnabled;
        float oldVitalsMax = Config.neuralControlVitalsMaxAmount;
        float oldFollowMax = Config.neuralControlFollowMaxDistance;
        float oldGuardMax = Config.neuralControlGuardMaxRadius;
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_NEURAL));
            ConfigCategory category = configuration.getCategory(Config.CATEGORY_NEURAL_CONTROL);
            assertTrue(category.isChild());
            String[] keys = new String[] { "controlSwingAttackEnabled", "controlUseWorldInteractionEnabled",
                "controlDiggingEnabled", "controlDigMaxDuration", "controlMobUseEnabled", "controlTeleportEnabled",
                "controlTeleportRange", "controlExplodeEnabled", "controlShootEnabled", "controlShootMaxPotency",
                "controlPropelEnabled", "controlPropelMax", "controlTargetingEnabled", "controlTargetRange",
                "controlMovementControlEnabled", "controlCombatControlEnabled", "controlCapabilitiesEnabled",
                "controlVitalsEnabled", "controlVitalsMaxAmount", "controlFollowMaxDistance", "controlGuardMaxRadius" };
            for (String key : keys) {
                assertNotNull(category.get(key), "missing neural config key " + key);
                assertNotNull(category.get(key).comment);
                assertFalse(
                    category.get(key).comment.trim()
                        .isEmpty());
            }
            assertRange(category, "controlTeleportRange", "1.0", "32.0");
            assertRange(category, "controlShootMaxPotency", "0.1", "4.0");
            assertRange(category, "controlPropelMax", "0.1", "10.0");
            assertRange(category, "controlTargetRange", "1.0", "64.0");
            assertRange(category, "controlDigMaxDuration", "1.0", "1200.0");
            assertRange(category, "controlVitalsMaxAmount", "1.0", "100.0");
            assertRange(category, "controlFollowMaxDistance", "1.0", "64.0");
            assertRange(category, "controlGuardMaxRadius", "1.0", "64.0");

            category.get("controlSwingAttackEnabled")
                .setValue("false");
            category.get("controlUseWorldInteractionEnabled")
                .setValue("false");
            category.get("controlDiggingEnabled")
                .setValue("false");
            category.get("controlDigMaxDuration")
                .setValue("150");
            category.get("controlMobUseEnabled")
                .setValue("false");
            category.get("controlMovementControlEnabled")
                .setValue("false");
            category.get("controlCombatControlEnabled")
                .setValue("false");
            category.get("controlCapabilitiesEnabled")
                .setValue("false");
            category.get("controlVitalsEnabled")
                .setValue("false");
            category.get("controlVitalsMaxAmount")
                .setValue("37.5");
            category.get("controlFollowMaxDistance")
                .setValue("24.0");
            category.get("controlGuardMaxRadius")
                .setValue("48.0");
            category.get("controlTeleportEnabled")
                .setValue("true");
            category.get("controlTeleportRange")
                .setValue("16.0");
            category.get("controlExplodeEnabled")
                .setValue("true");
            category.get("controlShootEnabled")
                .setValue("true");
            category.get("controlShootMaxPotency")
                .setValue("2.5");
            category.get("controlPropelEnabled")
                .setValue("true");
            category.get("controlPropelMax")
                .setValue("5.5");
            category.get("controlTargetingEnabled")
                .setValue("true");
            category.get("controlTargetRange")
                .setValue("48.0");
            configuration.save();

            Config.neuralControlSwingAttackEnabled = true;
            Config.neuralControlUseWorldInteractionEnabled = true;
            Config.neuralControlDiggingEnabled = true;
            Config.neuralControlDigMaxDuration = 200;
            Config.neuralControlMobUseEnabled = true;
            Config.neuralControlMovementControlEnabled = true;
            Config.neuralControlCombatControlEnabled = true;
            Config.neuralControlCapabilitiesEnabled = true;
            Config.neuralControlVitalsEnabled = true;
            Config.neuralControlVitalsMaxAmount = 20.0F;
            Config.neuralControlFollowMaxDistance = 16.0F;
            Config.neuralControlGuardMaxRadius = 32.0F;
            Config.neuralControlTeleportEnabled = false;
            Config.neuralControlTeleportRange = 8.0F;
            Config.neuralControlExplodeEnabled = false;
            Config.neuralControlShootEnabled = false;
            Config.neuralControlShootMaxPotency = 1.0F;
            Config.neuralControlPropelEnabled = false;
            Config.neuralControlPropelMax = 2.0F;
            Config.neuralControlTargetingEnabled = false;
            Config.neuralControlTargetRange = 32.0F;
            Config.synchronizeConfiguration(file.toFile());

            assertFalse(Config.neuralControlSwingAttackEnabled);
            assertFalse(Config.neuralControlUseWorldInteractionEnabled);
            assertFalse(Config.neuralControlDiggingEnabled);
            assertEquals(150, Config.neuralControlDigMaxDuration);
            assertFalse(Config.neuralControlMobUseEnabled);
            assertFalse(Config.neuralControlMovementControlEnabled);
            assertFalse(Config.neuralControlCombatControlEnabled);
            assertFalse(Config.neuralControlCapabilitiesEnabled);
            assertFalse(Config.neuralControlVitalsEnabled);
            assertEquals(37.5F, Config.neuralControlVitalsMaxAmount, 0.0F);
            assertEquals(24.0F, Config.neuralControlFollowMaxDistance, 0.0F);
            assertEquals(48.0F, Config.neuralControlGuardMaxRadius, 0.0F);
            assertTrue(Config.neuralControlTeleportEnabled);
            assertEquals(16.0F, Config.neuralControlTeleportRange, 0.0F);
            assertTrue(Config.neuralControlExplodeEnabled);
            assertTrue(Config.neuralControlShootEnabled);
            assertEquals(2.5F, Config.neuralControlShootMaxPotency, 0.0F);
            assertTrue(Config.neuralControlPropelEnabled);
            assertEquals(5.5F, Config.neuralControlPropelMax, 0.0F);
            assertTrue(Config.neuralControlTargetingEnabled);
            assertEquals(48.0F, Config.neuralControlTargetRange, 0.0F);
        } finally {
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            deleteRecursively(tempDir.toFile());
            Config.neuralControlTeleportEnabled = oldTeleportEnabled;
            Config.neuralControlTeleportRange = oldTeleportRange;
            Config.neuralControlExplodeEnabled = oldExplodeEnabled;
            Config.neuralControlShootEnabled = oldShootEnabled;
            Config.neuralControlShootMaxPotency = oldShootMax;
            Config.neuralControlPropelEnabled = oldPropelEnabled;
            Config.neuralControlPropelMax = oldPropelMax;
            Config.neuralControlTargetingEnabled = oldTargetingEnabled;
            Config.neuralControlTargetRange = oldTargetRange;
            Config.neuralControlSwingAttackEnabled = oldSwingAttackEnabled;
            Config.neuralControlUseWorldInteractionEnabled = oldUseWorldInteractionEnabled;
            Config.neuralControlDiggingEnabled = oldDiggingEnabled;
            Config.neuralControlDigMaxDuration = oldDigMaxDuration;
            Config.neuralControlMobUseEnabled = oldMobUseEnabled;
            Config.neuralControlMovementControlEnabled = oldMovementEnabled;
            Config.neuralControlCombatControlEnabled = oldCombatEnabled;
            Config.neuralControlCapabilitiesEnabled = oldCapabilitiesEnabled;
            Config.neuralControlVitalsEnabled = oldVitalsEnabled;
            Config.neuralControlVitalsMaxAmount = oldVitalsMax;
            Config.neuralControlFollowMaxDistance = oldFollowMax;
            Config.neuralControlGuardMaxRadius = oldGuardMax;
            Files.deleteIfExists(file);
        }
    }

    @Test
    void linkDefaultsAreSafeAndBounded() {
        assertFalse(Config.neuralDebugConnectorEnabled, "debug connector is opt-in off by default");
        assertTrue(Config.neuralLinkEnabled, "physical neural link master gate defaults on");
        assertEquals(8, Config.neuralLinkMaxEndpoints);
        assertTrue(Config.neuralLinkMaxEndpoints >= 1 && Config.neuralLinkMaxEndpoints <= 32);
        assertEquals(8.0F, Config.neuralLinkPairRange, 0.0F);
        assertTrue(Config.neuralLinkPairRange >= 1.0F && Config.neuralLinkPairRange <= 32.0F);
    }

    @Test
    void linkCategoryKeysRoundTripThroughConfigFile() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-neural-link-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-link-config-");
        minecraftHomeField.set(null, tempDir.toFile());
        boolean oldEnabled = Config.neuralLinkEnabled;
        int oldMaxEndpoints = Config.neuralLinkMaxEndpoints;
        float oldPairRange = Config.neuralLinkPairRange;
        boolean oldDebugConnector = Config.neuralDebugConnectorEnabled;
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            ConfigCategory rootCategory = configuration.getCategory(Config.CATEGORY_NEURAL);
            ConfigCategory linkCategory = configuration.getCategory(Config.CATEGORY_NEURAL_LINK);
            assertTrue(linkCategory.isChild());
            assertNotNull(rootCategory.get("debugConnectorEnabled"));
            assertTrue(
                rootCategory.get("debugConnectorEnabled").comment.toUpperCase()
                    .contains("DEBUGGING"),
                "debug connector key must be clearly labeled for debugging");
            for (String key : new String[] { "linkEnabled", "linkMaxEndpoints", "linkPairRange" }) {
                assertNotNull(linkCategory.get(key), "missing neural.link config key " + key);
                assertNotNull(linkCategory.get(key).comment);
                assertFalse(
                    linkCategory.get(key).comment.trim()
                        .isEmpty());
            }
            assertRange(linkCategory, "linkMaxEndpoints", "1", "32");
            assertRange(linkCategory, "linkPairRange", "1.0", "32.0");

            rootCategory.get("debugConnectorEnabled")
                .setValue("true");
            linkCategory.get("linkEnabled")
                .setValue("false");
            linkCategory.get("linkMaxEndpoints")
                .setValue("24");
            linkCategory.get("linkPairRange")
                .setValue("20.5");
            configuration.save();

            Config.neuralLinkEnabled = true;
            Config.neuralLinkMaxEndpoints = 8;
            Config.neuralLinkPairRange = 8.0F;
            Config.neuralDebugConnectorEnabled = false;
            Config.synchronizeConfiguration(file.toFile());

            assertTrue(Config.neuralDebugConnectorEnabled);
            assertFalse(Config.neuralLinkEnabled);
            assertEquals(24, Config.neuralLinkMaxEndpoints);
            assertEquals(20.5F, Config.neuralLinkPairRange, 0.0F);
        } finally {
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            deleteRecursively(tempDir.toFile());
            Config.neuralLinkEnabled = oldEnabled;
            Config.neuralLinkMaxEndpoints = oldMaxEndpoints;
            Config.neuralLinkPairRange = oldPairRange;
            Config.neuralDebugConnectorEnabled = oldDebugConnector;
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
