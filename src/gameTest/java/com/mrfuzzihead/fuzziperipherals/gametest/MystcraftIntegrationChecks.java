package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftAccess;
import com.xcompwiz.mystcraft.data.ModBlocks;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real Mystcraft writing-desk and API initialization checks. */
final class MystcraftIntegrationChecks {

    private static final int X = 410;
    private static final int Y = 120;
    private static final int Z = 8;

    private MystcraftIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("Mystcraft")) {
            return;
        }
        GameTestChecks.check("Mystcraft integration: module loaded", ModuleRegistry.isLoaded("mystcraft"));
        GameTestChecks.check("Mystcraft integration: API initialized", MystcraftAccess.pageApi != null);
        Block desk = ModBlocks.writingdesk;
        GameTestChecks.check("Mystcraft integration: writing desk exists", desk != null);
        if (desk == null) {
            return;
        }
        world.setBlock(X, Y, Z, desk, 0, 3);
        world.setBlock(X, Y, Z + 1, desk, 8, 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check(
            "Mystcraft integration: writing desk resolves",
            IntegrationTestSupport.hasType(peripheral, "mystcraft_writing_desk"));
        GameTestChecks.check(
            "Mystcraft integration: writing desk exposes capacity",
            IntegrationTestSupport.hasMethod(peripheral, "getMaxNotebookCount"));
        Object[] result = IntegrationTestSupport.call(peripheral, "getMaxNotebookCount");
        GameTestChecks
            .check("Mystcraft integration: writing desk callable", result != null && result[0] instanceof Number);
    }
}
