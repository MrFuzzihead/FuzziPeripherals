package com.mrfuzzihead.fuzziperipherals.gametest;

import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import cpw.mods.fml.common.Loader;

/** Cross-module matrix checks: every optional module resolves to a loaded/disabled state and an adapter. */
final class IntegrationMatrixChecks {

    private static final String[][] ENTRIES = { { "IC2", "ic2", "fuzziperipherals_ic2_machine" },
        { "appliedenergistics2", "ae2", "fuzziperipherals_ae2_me_bridge" },
        { "Railcraft", "railcraft", "fuzziperipherals_railcraft_boiler" },
        { "Thaumcraft", "thaumcraft", "thaumcraft_aspect_container" }, { "Forestry", "forestry", "forestry_bees" },
        { "BinnieCore", "binnie", "fuzziperipherals_binnie_machine" },
        { "CoFHCore", "cofh", "fuzziperipherals_cofh_inventory" },
        { "BuildCraft|Core", "buildcraft", "fuzziperipherals_buildcraft_pipe" },
        { "EnderStorage", "enderstorage", "fuzziperipherals_enderstorage_frequency" },
        { "ComputerCraft", "peripheral_rack", "fuzziperipherals_peripheral_rack" },
        { "TConstruct", "tmechworks", "fuzziperipherals_tmechworks_drawbridge" },
        { "MineFactoryReloaded", "mfr", "fuzziperipherals_mfr_deep_storage" },
        { "Mystcraft", "mystcraft", "fuzziperipherals_mystcraft_desk" },
        { "Railcraft", "ticket_machine", "fuzziperipherals_ticket_machine" },
        { "ThermalExpansion", "thermal_expansion", "fuzziperipherals_thermal_machine" },
        { "ThermalDynamics", "thermal_dynamics", "fuzziperipherals_thermal_duct" } };

    private IntegrationMatrixChecks() {}

    static void run() {
        for (String[] entry : ENTRIES) {
            String modId = entry[0];
            String moduleId = entry[1];
            String sourceId = entry[2];
            boolean present = Loader.isModLoaded(modId);
            boolean loaded = ModuleRegistry.isLoaded(moduleId);
            boolean registered = hasModule(moduleId);
            boolean adapter = AdapterRegistry.isRegistered(sourceId);
            GameTestChecks.check("integration matrix: " + moduleId + " module is registered", registered);
            GameTestChecks
                .check("integration matrix: " + moduleId + " loaded state matches " + modId, present == loaded);
            if (present) {
                GameTestChecks.check("integration matrix: " + moduleId + " adapter is registered", adapter);
            } else {
                GameTestChecks.check(
                    "integration matrix: " + moduleId + " is recorded as disabled",
                    ModuleRegistry.getDisabledModules()
                        .contains(moduleId));
            }
        }
    }

    private static boolean hasModule(String id) {
        for (IModule module : ModuleRegistry.getModules()) {
            if (module.getId()
                .equals(id)) {
                return true;
            }
        }
        return false;
    }
}
