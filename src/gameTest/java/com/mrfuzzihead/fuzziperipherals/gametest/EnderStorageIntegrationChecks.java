package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;

import codechicken.enderstorage.EnderStorage;
import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real EnderStorage chest frequency/colour coverage. */
final class EnderStorageIntegrationChecks {

    private static final int X = 360;
    private static final int Y = 120;
    private static final int Z = 8;

    private EnderStorageIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("EnderStorage")) {
            return;
        }
        GameTestChecks.check("EnderStorage integration: module loaded", ModuleRegistry.isLoaded("enderstorage"));
        Block chest = EnderStorage.blockEnderChest;
        GameTestChecks.check("EnderStorage integration: chest block exists", chest != null);
        if (chest == null) {
            return;
        }
        world.setBlock(X, Y, Z, chest, 0, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("EnderStorage integration: chest resolves", peripheral != null);
        GameTestChecks.check(
            "EnderStorage integration: chest has frequency type",
            IntegrationTestSupport.hasType(peripheral, "ender_frequency"));
        GameTestChecks.check(
            "EnderStorage integration: chest has getFrequency",
            IntegrationTestSupport.hasMethod(peripheral, "getFrequency"));
        GameTestChecks.check(
            "EnderStorage integration: chest has getColors",
            IntegrationTestSupport.hasMethod(peripheral, "getColors"));
        Object[] set = IntegrationTestSupport.call(peripheral, "setFrequency", 0x123);
        GameTestChecks
            .check("EnderStorage integration: setFrequency succeeds", set != null && Boolean.TRUE.equals(set[0]));
        Object[] frequency = IntegrationTestSupport.call(peripheral, "getFrequency");
        GameTestChecks.check(
            "EnderStorage integration: frequency round-trips",
            frequency != null && ((Number) frequency[0]).intValue() == 0x123);
        Object[] colors = IntegrationTestSupport.call(peripheral, "getColors");
        GameTestChecks.check(
            "EnderStorage integration: colours round-trip",
            colors != null && colors.length == 3
                && ((Number) colors[0]).intValue() == 2
                && ((Number) colors[1]).intValue() == 4
                && ((Number) colors[2]).intValue() == 8);
    }
}
