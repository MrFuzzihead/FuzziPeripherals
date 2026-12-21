package com.mrfuzzihead.fuzziperipherals.core.docs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class FuzzipResourceMountTest {

    @Test
    void containsTheBundledLuaFiles() throws Exception {
        FuzzipResourceMount mount = new FuzzipResourceMount();
        assertTrue(mount.exists("README"));
        assertTrue(mount.exists("docs"));
        assertTrue(mount.exists("multiperipheral"));
        assertTrue(mount.exists("examples/sensor.lua"));
        assertTrue(mount.exists("examples/environment_sensor.lua"));
        assertTrue(mount.exists("examples/player_interface.lua"));
        assertTrue(mount.exists("examples/teleporter.lua"));
        assertTrue(mount.exists("examples/tool_manipulator.lua"));
        assertTrue(mount.exists("localai"));
        assertTrue(mount.exists("examples/tts.lua"));
        assertTrue(mount.exists("examples/localai.lua"));
        assertTrue(mount.exists("examples/computer_upgrade.lua"));
        assertTrue(mount.exists("examples/glasses.lua"));
        assertTrue(mount.exists("examples/glasses_widgets.lua"));
        assertTrue(mount.exists("examples/glasses_world.lua"));
        assertTrue(mount.exists("examples/neural.lua"));
        assertTrue(mount.exists("examples/neural_modules.lua"));
        assertTrue(mount.exists("examples/neural_control.lua"));
        assertTrue(mount.exists("examples/neural_bay.lua"));
        assertTrue(mount.exists("examples/neural_mob.lua"));
        assertTrue(mount.exists("examples/neural_glasses.lua"));
        assertTrue(mount.isDirectory(""));
        assertTrue(mount.isDirectory("examples"));
        assertFalse(mount.exists("missing"));

        List<String> root = new ArrayList<>();
        mount.list("", root);
        assertTrue(root.contains("README"));
        assertTrue(root.contains("docs"));
        assertTrue(root.contains("multiperipheral"));
        assertTrue(root.contains("examples"));

        List<String> examples = new ArrayList<>();
        mount.list("examples", examples);
        assertTrue(examples.contains("sensor.lua"));
        assertTrue(examples.contains("environment_sensor.lua"));
        assertTrue(examples.contains("player_interface.lua"));
        assertTrue(examples.contains("teleporter.lua"));
        assertTrue(examples.contains("tool_manipulator.lua"));
        assertTrue(examples.contains("tts.lua"));
        assertTrue(examples.contains("localai.lua"));
        assertTrue(examples.contains("computer_upgrade.lua"));
        assertTrue(examples.contains("glasses.lua"));
        assertTrue(examples.contains("glasses_widgets.lua"));
        assertTrue(examples.contains("glasses_world.lua"));
        assertTrue(examples.contains("neural.lua"));
        assertTrue(examples.contains("neural_modules.lua"));
        assertTrue(examples.contains("neural_control.lua"));
        assertTrue(examples.contains("neural_bay.lua"));
        assertTrue(examples.contains("neural_mob.lua"));
        assertTrue(examples.contains("neural_glasses.lua"));

        try (InputStream stream = mount.openForRead("README")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[128];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
            assertTrue(text.contains("FuzziPeripherals"));
        }

        String neural = readAll(mount, "examples/neural.lua");
        assertTrue(neural.contains("neural."));

        String neuralModules = readAll(mount, "examples/neural_modules.lua");
        assertTrue(neuralModules.contains("K0_NEURAL_MODULES_OK"));
        assertTrue(neuralModules.contains("listModules"));
        assertTrue(neuralModules.contains("hasModule"));
        assertTrue(neuralModules.contains("getModule"));

        String neuralControl = readAll(mount, "examples/neural_control.lua");
        assertTrue(neuralControl.contains("K1_NEURAL_CONTROL_MISSING"));
        assertTrue(neuralControl.contains("K1_NEURAL_CONTROL_SELFTEST_OK"));
        assertTrue(neuralControl.contains("controlEnabled=true"));
        assertTrue(neuralControl.contains("fuzziperipherals:neural_control"));
        assertTrue(neuralControl.contains("neural_control_chip"));
        assertTrue(neuralControl.contains("controlDiggingEnabled"));
        assertTrue(neuralControl.contains("controlMobUseEnabled"));
        assertTrue(neuralControl.contains("stopDigging"));
        assertTrue(neuralControl.contains("getHealth"));
        assertTrue(neuralControl.contains("follow"));
        assertTrue(neuralControl.contains("guard"));
        assertTrue(neuralControl.contains("controlMovementControlEnabled"));
        assertTrue(neuralControl.contains("controlVitalsEnabled"));
        assertTrue(neuralControl.contains("mount"));

        String neuralBay = readAll(mount, "examples/neural_bay.lua");
        assertTrue(neuralBay.contains("K2_PERIPHERAL_BAY_MISSING"));
        assertTrue(neuralBay.contains("K2_PERIPHERAL_BAY_SELFTEST_OK"));
        assertTrue(neuralBay.contains("K2_PERIPHERAL_BAY_SELFTEST_FAILED"));
        assertTrue(neuralBay.contains("K2_PERIPHERAL_BAY_LIST_OK"));
        assertTrue(neuralBay.contains("K2_PERIPHERAL_BAY_METHODS_OK"));
        assertTrue(neuralBay.contains("K2_PERIPHERAL_BAY_CALL_OK"));
        assertTrue(neuralBay.contains("fuzziperipherals:peripheral_bay"));

        String neuralMob = readAll(mount, "examples/neural_mob.lua");
        assertTrue(neuralMob.contains("K3_MOB_MISSING"));
        assertTrue(neuralMob.contains("K3_MOB_SELFTEST_OK"));
        assertTrue(neuralMob.contains("K3_MOB_SELFTEST_FAILED"));
        assertTrue(neuralMob.contains("K3_MOB_STATUS_OK"));
        assertTrue(neuralMob.contains("K3_MOB_METHODS_OK"));
        assertTrue(neuralMob.contains("fuzziperipherals:neural_control"));
        assertTrue(neuralMob.contains("neural_debug_connector"));
        assertTrue(neuralMob.contains("teleport"));
        assertTrue(neuralMob.contains("setMovementTarget"));
        assertTrue(neuralMob.contains("toggleJumping"));
        assertTrue(neuralMob.contains("dig"));
        assertTrue(neuralMob.contains("stopDigging"));
        assertTrue(neuralMob.contains("controlMobUseEnabled"));
        assertTrue(neuralMob.contains("getHealth"));
        assertTrue(neuralMob.contains("follow"));
        assertTrue(neuralMob.contains("guard"));
        assertTrue(neuralMob.contains("controlMovementControlEnabled"));
        assertTrue(neuralMob.contains("controlVitalsEnabled"));
        assertTrue(neuralMob.contains("mount"));

        String neuralGlasses = readAll(mount, "examples/neural_glasses.lua");
        assertTrue(neuralGlasses.contains("neural."));
        assertTrue(neuralGlasses.contains("glasses."));

        String docs = readAll(mount, "docs");
        assertTrue(docs.contains("local args = { ... }"));
    }

    private static String readAll(FuzzipResourceMount mount, String path) throws Exception {
        try (InputStream stream = mount.openForRead(path)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[128];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
