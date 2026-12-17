package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemBaublesNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHosts;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.Loader;

/** N1 server-thread registration checks for the neural module/item/API shell. */
final class NeuralChecks {

    private NeuralChecks() {}

    static void run(World world) {
        if (!Config.neuralEnabled) {
            return;
        }
        GameTestChecks.check("neural module is loaded", ModuleRegistry.isLoaded("neural"));
        GameTestChecks.check("neural interface item is registered", ContentRegistry.neuralInterface != null);
        if (ContentRegistry.neuralInterface == null) {
            return;
        }
        GameTestChecks.check(
            "neural interface item is a neural item",
            ContentRegistry.neuralInterface instanceof ItemNeuralInterface);
        GameTestChecks
            .check("neural host adapter is registered", AdapterRegistry.isRegistered("fuzziperipherals_neural_host"));
        GameTestChecks.check("N1 has no live neural hosts yet", NeuralHosts.size() == 0);

        if (Loader.isModLoaded("Baubles|Expanded")) {
            GameTestChecks.check(
                "neural interface uses the Baubles variant",
                ContentRegistry.neuralInterface instanceof ItemBaublesNeuralInterface);
            GameTestChecks.check("neural Baubles slot resolver is available", BaublesNeuralCompat.hasNeuralSlot());
            GameTestChecks.check(
                "neural dedicated brain slot is preferred",
                BaublesNeuralCompat.advertisedSlotType()
                    .equals(BaublesNeuralCompat.BRAIN_SLOT_TYPE));
        }
    }
}
