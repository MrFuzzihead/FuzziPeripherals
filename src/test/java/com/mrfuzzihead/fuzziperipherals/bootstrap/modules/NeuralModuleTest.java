package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.bootstrap.Modules;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputers;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralTerminalService;

class NeuralModuleTest {

    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;

    @BeforeEach
    void saveConfig() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
    }

    @AfterEach
    void restore() {
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        ModuleRegistry.reset();
        NeuralHostManager.resetForTest();
        NeuralTerminalService.resetForTest();
        GlassesServerEvents.reset();
    }

    @Test
    void moduleGatingFollowsCoreAdaptersAndNeuralFlags() {
        NeuralModule module = new NeuralModule();
        assertEquals("neural", module.getId());

        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = false;
        assertFalse(module.canLoad());

        Config.neuralEnabled = true;
        assertTrue(module.canLoad());

        Config.adaptersEnabled = false;
        assertFalse(module.canLoad());

        Config.adaptersEnabled = true;
        Config.coreEnabled = false;
        assertFalse(module.canLoad());
    }

    @Test
    void builtinRegistrationPlacesNeuralAfterGlasses() {
        ModuleRegistry.reset();
        Modules.registerBuiltins();
        List<String> ids = new ArrayList<>();
        ModuleRegistry.getModules()
            .forEach(module -> ids.add(module.getId()));
        int glasses = ids.indexOf("glasses");
        int neural = ids.indexOf("neural");
        assertTrue(glasses >= 0, "glasses module must be registered");
        assertTrue(neural > glasses, "neural module must be registered after glasses");
    }

    @Test
    void serverStoppingResetsNeuralAndGlassesRuntimeState() {
        NeuralHostManager.resetForTest();
        NeuralTerminalService.resetForTest();
        GlassesServerEvents.reset();
        NeuralComputers.expect(34);
        AtomicBoolean taskRan = new AtomicBoolean();
        GlassesServerEvents.enqueueTask(() -> taskRan.set(true));

        new NeuralModule().serverStopping(null);

        assertFalse(NeuralComputers.isExpected(34));
        assertEquals(0, NeuralHostManager.getActiveHostCount());
        GlassesServerEvents.drainTasksForTest();
        assertFalse(taskRan.get(), "queued glasses tasks are cleared on server stop");
    }

    @Test
    void recipeOutputIsFreshAndCarriesNoCopiedIdentity() {
        ItemStack output = NeuralModule.createRecipeOutput(new ItemNeuralInterface());
        assertEquals(1, output.stackSize);
        assertEquals(null, output.getTagCompound());
        assertEquals(null, NeuralNbt.getRoot(output));
        assertFalse(NeuralNbt.hasComputerId(output));
        assertFalse(NeuralNbt.hasInstanceId(output));
    }
}
