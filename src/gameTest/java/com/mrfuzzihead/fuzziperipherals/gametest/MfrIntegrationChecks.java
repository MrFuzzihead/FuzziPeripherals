package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.api.peripheral.IPeripheral;
import powercrystals.minefactoryreloaded.setup.Machine;

/** Real MFR machine registration and deep-storage adapter checks. */
final class MfrIntegrationChecks {

    private static final int X = 400;
    private static final int Y = 120;
    private static final int Z = 8;

    private MfrIntegrationChecks() {}

    static void run(World world) {
        if (!Loader.isModLoaded("MineFactoryReloaded")) {
            return;
        }
        GameTestChecks.check("MFR integration: module loaded", ModuleRegistry.isLoaded("mfr"));
        Block block = Machine.DeepStorageUnit.getBlock();
        GameTestChecks.check("MFR integration: deep-storage block exists", block != null);
        if (block == null) {
            return;
        }
        world.setBlock(X, Y, Z, block, Machine.DeepStorageUnit.getMeta(), 3);
        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check(
            "MFR integration: deep storage resolves",
            IntegrationTestSupport.hasType(peripheral, "mfr_deep_storage"));
        GameTestChecks.check(
            "MFR integration: deep storage exposes count",
            IntegrationTestSupport.hasMethod(peripheral, "getMaxStoredItems"));
        Object[] max = IntegrationTestSupport.call(peripheral, "getMaxStoredItems");
        GameTestChecks.check("MFR integration: deep storage callable", max != null && max[0] instanceof Number);

        Machine[] machines = { Machine.AutoAnvil, Machine.AutoDisenchanter, Machine.AutoEnchanter, Machine.AutoJukebox,
            Machine.AutoSpawner, Machine.Chronotyper, Machine.ChunkLoader, Machine.Ejector, Machine.Harvester };
        String[] methods = { "getRepairOnly", "getRepeat", "getTargetLevel", "getCanPlay", "getSpawnExact",
            "getMoveAdults", "getRadius", "getIsWhitelist", "getShearLeaves" };
        String[] setters = { "setRepairOnly", "setRepeat", "setTargetLevel", "copy", "setSpawnExact", "setMoveAdults",
            "setRadius", "setIsWhitelist", "setShearLeaves" };
        Object[][] setterArgs = { { true }, { true }, { 10 }, {}, { true }, { true }, { (short) 2 }, { true },
            { true } };
        Object[] expectedValues = { Boolean.TRUE, Boolean.TRUE, 10, null, Boolean.TRUE, Boolean.TRUE, (short) 2,
            Boolean.TRUE, Boolean.TRUE };
        for (int i = 0; i < machines.length; i++) {
            Machine machine = machines[i];
            int x = X + 4 + i * 2;
            world.setBlock(x, Y, Z, machine.getBlock(), machine.getMeta(), 3);
            IPeripheral machinePeripheral = IntegrationTestSupport.resolve(world, x, Y, Z);
            GameTestChecks.check(
                "MFR integration: " + machine.getInternalName() + " resolves",
                IntegrationTestSupport.hasMethod(machinePeripheral, methods[i]));
            Object[] value = IntegrationTestSupport.call(machinePeripheral, methods[i]);
            GameTestChecks.check(
                "MFR integration: " + machine.getInternalName() + " callable",
                value != null && value.length > 0);
            Object[] setterResult = IntegrationTestSupport.call(machinePeripheral, setters[i], setterArgs[i]);
            GameTestChecks
                .check("MFR integration: " + machine.getInternalName() + " setter callable", setterResult != null);
            if (expectedValues[i] != null) {
                Object[] updated = IntegrationTestSupport.call(machinePeripheral, methods[i]);
                GameTestChecks.check(
                    "MFR integration: " + machine.getInternalName() + " getter reflects setter",
                    matches(updated, expectedValues[i]));
            }
        }

        IPeripheral ejector = IntegrationTestSupport.resolve(world, X + 4 + 7 * 2, Y, Z);
        IntegrationTestSupport.call(ejector, "setMatchMeta", true);
        Object[] meta = IntegrationTestSupport.call(ejector, "getMatchMeta");
        GameTestChecks.check(
            "MFR integration: ejector match-meta follows GUI semantics",
            meta != null && meta.length > 0 && Boolean.TRUE.equals(meta[0]));
    }

    private static boolean matches(Object[] result, Object expected) {
        if (result == null || result.length == 0 || result[0] == null) {
            return false;
        }
        if (expected instanceof Boolean) {
            return expected.equals(result[0]);
        }
        if (expected instanceof Number && result[0] instanceof Number) {
            return ((Number) expected).intValue() == ((Number) result[0]).intValue();
        }
        return expected.equals(result[0]);
    }
}
