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
    void kineticK4DefaultsAreOptOutAndWorldInteractionEnabled() {
        assertTrue(Config.neuralKineticSwingAttackEnabled, "kinetic swing attack defaults on");
        assertTrue(Config.neuralKineticUseWorldInteractionEnabled, "kinetic use world interaction defaults on");
        assertTrue(Config.neuralKineticTeleportEnabled, "kinetic teleport defaults on");
        assertEquals(8.0F, Config.neuralKineticTeleportRange, 0.0F);
        assertTrue(Config.neuralKineticTeleportRange >= 1.0F && Config.neuralKineticTeleportRange <= 32.0F);
        assertTrue(Config.neuralKineticExplodeEnabled, "kinetic explode defaults on");
        assertTrue(Config.neuralKineticShootEnabled, "kinetic shoot defaults on");
        assertEquals(1.0F, Config.neuralKineticShootMaxPotency, 0.0F);
        assertTrue(Config.neuralKineticShootMaxPotency >= 0.1F && Config.neuralKineticShootMaxPotency <= 4.0F);
        assertTrue(Config.neuralKineticPropelEnabled, "kinetic propel defaults on");
        assertEquals(2.0F, Config.neuralKineticPropelMax, 0.0F);
        assertTrue(Config.neuralKineticPropelMax >= 0.1F && Config.neuralKineticPropelMax <= 10.0F);
        assertTrue(Config.neuralKineticTargetingEnabled, "kinetic targeting defaults on");
        assertEquals(32.0F, Config.neuralKineticTargetRange, 0.0F);
        assertTrue(Config.neuralKineticTargetRange >= 1.0F && Config.neuralKineticTargetRange <= 64.0F);
    }

    @Test
    void kineticK5aDefaultsAreOptOut() {
        assertTrue(Config.neuralKineticDiggingEnabled, "kinetic digging defaults on");
        assertEquals(200, Config.neuralKineticDigMaxDuration);
        assertTrue(Config.neuralKineticDigMaxDuration >= 1 && Config.neuralKineticDigMaxDuration <= 1200);
        assertTrue(Config.neuralKineticMobUseEnabled, "kinetic mob use defaults on");
    }

    @Test
    void kineticK5bDefaultsAreOptOut() {
        assertTrue(Config.neuralKineticMovementControlEnabled, "kinetic movement control defaults on");
        assertTrue(Config.neuralKineticCombatControlEnabled, "kinetic combat control defaults on");
        assertTrue(Config.neuralKineticCapabilitiesEnabled, "kinetic capabilities default on");
        assertTrue(Config.neuralKineticVitalsEnabled, "kinetic vitals defaults on");
        assertEquals(20.0F, Config.neuralKineticVitalsMaxAmount, 0.0F);
        assertTrue(Config.neuralKineticVitalsMaxAmount >= 1.0F && Config.neuralKineticVitalsMaxAmount <= 100.0F);
        assertEquals(16.0F, Config.neuralKineticFollowMaxDistance, 0.0F);
        assertTrue(Config.neuralKineticFollowMaxDistance >= 1.0F && Config.neuralKineticFollowMaxDistance <= 64.0F);
        assertEquals(32.0F, Config.neuralKineticGuardMaxRadius, 0.0F);
        assertTrue(Config.neuralKineticGuardMaxRadius >= 1.0F && Config.neuralKineticGuardMaxRadius <= 64.0F);
    }

    @Test
    void kineticK4CategoryKeysRoundTripThroughConfigFile() throws Exception {
        Path file = Files.createTempFile("fuzziperipherals-neural-k3-", ".cfg");
        Field configurationField = Config.class.getDeclaredField("configuration");
        configurationField.setAccessible(true);
        Object previousConfiguration = configurationField.get(null);
        Field minecraftHomeField = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHomeField.setAccessible(true);
        Object previousHome = minecraftHomeField.get(null);
        Path tempDir = Files.createTempDirectory("fuzziperipherals-k3-config-");
        minecraftHomeField.set(null, tempDir.toFile());

        boolean oldTeleportEnabled = Config.neuralKineticTeleportEnabled;
        float oldTeleportRange = Config.neuralKineticTeleportRange;
        boolean oldExplodeEnabled = Config.neuralKineticExplodeEnabled;
        boolean oldShootEnabled = Config.neuralKineticShootEnabled;
        float oldShootMax = Config.neuralKineticShootMaxPotency;
        boolean oldPropelEnabled = Config.neuralKineticPropelEnabled;
        float oldPropelMax = Config.neuralKineticPropelMax;
        boolean oldTargetingEnabled = Config.neuralKineticTargetingEnabled;
        float oldTargetRange = Config.neuralKineticTargetRange;
        boolean oldSwingAttackEnabled = Config.neuralKineticSwingAttackEnabled;
        boolean oldUseWorldInteractionEnabled = Config.neuralKineticUseWorldInteractionEnabled;
        boolean oldDiggingEnabled = Config.neuralKineticDiggingEnabled;
        int oldDigMaxDuration = Config.neuralKineticDigMaxDuration;
        boolean oldMobUseEnabled = Config.neuralKineticMobUseEnabled;
        boolean oldMovementEnabled = Config.neuralKineticMovementControlEnabled;
        boolean oldCombatEnabled = Config.neuralKineticCombatControlEnabled;
        boolean oldCapabilitiesEnabled = Config.neuralKineticCapabilitiesEnabled;
        boolean oldVitalsEnabled = Config.neuralKineticVitalsEnabled;
        float oldVitalsMax = Config.neuralKineticVitalsMaxAmount;
        float oldFollowMax = Config.neuralKineticFollowMaxDistance;
        float oldGuardMax = Config.neuralKineticGuardMaxRadius;
        try {
            Config.synchronizeConfiguration(file.toFile());
            Configuration configuration = Config.getConfiguration();
            assertNotNull(configuration);
            assertTrue(
                configuration.getCategoryNames()
                    .contains(Config.CATEGORY_NEURAL));
            ConfigCategory category = configuration.getCategory(Config.CATEGORY_NEURAL);
            String[] keys = new String[] { "kineticSwingAttackEnabled", "kineticUseWorldInteractionEnabled",
                "kineticDiggingEnabled", "kineticDigMaxDuration", "kineticMobUseEnabled", "kineticTeleportEnabled",
                "kineticTeleportRange", "kineticExplodeEnabled", "kineticShootEnabled", "kineticShootMaxPotency",
                "kineticPropelEnabled", "kineticPropelMax", "kineticTargetingEnabled", "kineticTargetRange",
                "kineticMovementControlEnabled", "kineticCombatControlEnabled", "kineticCapabilitiesEnabled",
                "kineticVitalsEnabled", "kineticVitalsMaxAmount", "kineticFollowMaxDistance", "kineticGuardMaxRadius" };
            for (String key : keys) {
                assertNotNull(category.get(key), "missing neural config key " + key);
                assertNotNull(category.get(key).comment);
                assertFalse(
                    category.get(key).comment.trim()
                        .isEmpty());
            }
            assertRange(category, "kineticTeleportRange", "1.0", "32.0");
            assertRange(category, "kineticShootMaxPotency", "0.1", "4.0");
            assertRange(category, "kineticPropelMax", "0.1", "10.0");
            assertRange(category, "kineticTargetRange", "1.0", "64.0");
            assertRange(category, "kineticDigMaxDuration", "1.0", "1200.0");
            assertRange(category, "kineticVitalsMaxAmount", "1.0", "100.0");
            assertRange(category, "kineticFollowMaxDistance", "1.0", "64.0");
            assertRange(category, "kineticGuardMaxRadius", "1.0", "64.0");

            category.get("kineticSwingAttackEnabled")
                .setValue("false");
            category.get("kineticUseWorldInteractionEnabled")
                .setValue("false");
            category.get("kineticDiggingEnabled")
                .setValue("false");
            category.get("kineticDigMaxDuration")
                .setValue("150");
            category.get("kineticMobUseEnabled")
                .setValue("false");
            category.get("kineticMovementControlEnabled")
                .setValue("false");
            category.get("kineticCombatControlEnabled")
                .setValue("false");
            category.get("kineticCapabilitiesEnabled")
                .setValue("false");
            category.get("kineticVitalsEnabled")
                .setValue("false");
            category.get("kineticVitalsMaxAmount")
                .setValue("37.5");
            category.get("kineticFollowMaxDistance")
                .setValue("24.0");
            category.get("kineticGuardMaxRadius")
                .setValue("48.0");
            category.get("kineticTeleportEnabled")
                .setValue("true");
            category.get("kineticTeleportRange")
                .setValue("16.0");
            category.get("kineticExplodeEnabled")
                .setValue("true");
            category.get("kineticShootEnabled")
                .setValue("true");
            category.get("kineticShootMaxPotency")
                .setValue("2.5");
            category.get("kineticPropelEnabled")
                .setValue("true");
            category.get("kineticPropelMax")
                .setValue("5.5");
            category.get("kineticTargetingEnabled")
                .setValue("true");
            category.get("kineticTargetRange")
                .setValue("48.0");
            configuration.save();

            Config.neuralKineticSwingAttackEnabled = true;
            Config.neuralKineticUseWorldInteractionEnabled = true;
            Config.neuralKineticDiggingEnabled = true;
            Config.neuralKineticDigMaxDuration = 200;
            Config.neuralKineticMobUseEnabled = true;
            Config.neuralKineticMovementControlEnabled = true;
            Config.neuralKineticCombatControlEnabled = true;
            Config.neuralKineticCapabilitiesEnabled = true;
            Config.neuralKineticVitalsEnabled = true;
            Config.neuralKineticVitalsMaxAmount = 20.0F;
            Config.neuralKineticFollowMaxDistance = 16.0F;
            Config.neuralKineticGuardMaxRadius = 32.0F;
            Config.neuralKineticTeleportEnabled = false;
            Config.neuralKineticTeleportRange = 8.0F;
            Config.neuralKineticExplodeEnabled = false;
            Config.neuralKineticShootEnabled = false;
            Config.neuralKineticShootMaxPotency = 1.0F;
            Config.neuralKineticPropelEnabled = false;
            Config.neuralKineticPropelMax = 2.0F;
            Config.neuralKineticTargetingEnabled = false;
            Config.neuralKineticTargetRange = 32.0F;
            Config.synchronizeConfiguration(file.toFile());

            assertFalse(Config.neuralKineticSwingAttackEnabled);
            assertFalse(Config.neuralKineticUseWorldInteractionEnabled);
            assertFalse(Config.neuralKineticDiggingEnabled);
            assertEquals(150, Config.neuralKineticDigMaxDuration);
            assertFalse(Config.neuralKineticMobUseEnabled);
            assertFalse(Config.neuralKineticMovementControlEnabled);
            assertFalse(Config.neuralKineticCombatControlEnabled);
            assertFalse(Config.neuralKineticCapabilitiesEnabled);
            assertFalse(Config.neuralKineticVitalsEnabled);
            assertEquals(37.5F, Config.neuralKineticVitalsMaxAmount, 0.0F);
            assertEquals(24.0F, Config.neuralKineticFollowMaxDistance, 0.0F);
            assertEquals(48.0F, Config.neuralKineticGuardMaxRadius, 0.0F);
            assertTrue(Config.neuralKineticTeleportEnabled);
            assertEquals(16.0F, Config.neuralKineticTeleportRange, 0.0F);
            assertTrue(Config.neuralKineticExplodeEnabled);
            assertTrue(Config.neuralKineticShootEnabled);
            assertEquals(2.5F, Config.neuralKineticShootMaxPotency, 0.0F);
            assertTrue(Config.neuralKineticPropelEnabled);
            assertEquals(5.5F, Config.neuralKineticPropelMax, 0.0F);
            assertTrue(Config.neuralKineticTargetingEnabled);
            assertEquals(48.0F, Config.neuralKineticTargetRange, 0.0F);
        } finally {
            configurationField.set(null, previousConfiguration);
            minecraftHomeField.set(null, previousHome);
            deleteRecursively(tempDir.toFile());
            Config.neuralKineticTeleportEnabled = oldTeleportEnabled;
            Config.neuralKineticTeleportRange = oldTeleportRange;
            Config.neuralKineticExplodeEnabled = oldExplodeEnabled;
            Config.neuralKineticShootEnabled = oldShootEnabled;
            Config.neuralKineticShootMaxPotency = oldShootMax;
            Config.neuralKineticPropelEnabled = oldPropelEnabled;
            Config.neuralKineticPropelMax = oldPropelMax;
            Config.neuralKineticTargetingEnabled = oldTargetingEnabled;
            Config.neuralKineticTargetRange = oldTargetRange;
            Config.neuralKineticSwingAttackEnabled = oldSwingAttackEnabled;
            Config.neuralKineticUseWorldInteractionEnabled = oldUseWorldInteractionEnabled;
            Config.neuralKineticDiggingEnabled = oldDiggingEnabled;
            Config.neuralKineticDigMaxDuration = oldDigMaxDuration;
            Config.neuralKineticMobUseEnabled = oldMobUseEnabled;
            Config.neuralKineticMovementControlEnabled = oldMovementEnabled;
            Config.neuralKineticCombatControlEnabled = oldCombatEnabled;
            Config.neuralKineticCapabilitiesEnabled = oldCapabilitiesEnabled;
            Config.neuralKineticVitalsEnabled = oldVitalsEnabled;
            Config.neuralKineticVitalsMaxAmount = oldVitalsMax;
            Config.neuralKineticFollowMaxDistance = oldFollowMax;
            Config.neuralKineticGuardMaxRadius = oldGuardMax;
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
