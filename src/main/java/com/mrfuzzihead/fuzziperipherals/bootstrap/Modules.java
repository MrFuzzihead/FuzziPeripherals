package com.mrfuzzihead.fuzziperipherals.bootstrap;

import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.AE2Module;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.BinnieModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.BuildCraftModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.CoFHModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ComputerCraftMetadataModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ComputerUpgradeModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.CoreModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.DocsModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.EnderStorageModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.EnvironmentModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ForestryModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.GenericModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.GlassesModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.IC2Module;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ItemSelectorModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.MfrModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.MystcraftModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.NeuralModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PeripheralRackModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PlayerInterfaceModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PocketContainerModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PocketMotionModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PosteaCompatModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.RailcraftModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.SensorModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.TeleporterModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ThaumcraftModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ThermalDynamicsModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ThermalExpansionModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.TicketMachineModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.TinkersMechworksModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.ToolHostModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.TurtleUtilityModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.VanillaModule;

/**
 * The built-in module list, in load order.
 */
public final class Modules {

    private Modules() {}

    public static void registerBuiltins() {
        ModuleRegistry.register(new CoreModule());
        ModuleRegistry.register(new ComputerUpgradeModule());
        ModuleRegistry.register(new ComputerCraftMetadataModule());
        ModuleRegistry.register(new GenericModule());
        ModuleRegistry.register(new GlassesModule());
        ModuleRegistry.register(new NeuralModule());
        ModuleRegistry.register(new IC2Module());
        ModuleRegistry.register(new RailcraftModule());
        ModuleRegistry.register(new TicketMachineModule());
        ModuleRegistry.register(new ThaumcraftModule());
        ModuleRegistry.register(new ForestryModule());
        ModuleRegistry.register(new BinnieModule());
        ModuleRegistry.register(new BuildCraftModule());
        ModuleRegistry.register(new EnderStorageModule());
        ModuleRegistry.register(new CoFHModule());
        ModuleRegistry.register(new MfrModule());
        ModuleRegistry.register(new MystcraftModule());
        ModuleRegistry.register(new ThermalExpansionModule());
        ModuleRegistry.register(new TinkersMechworksModule());
        ModuleRegistry.register(new ThermalDynamicsModule());
        ModuleRegistry.register(new DocsModule());
        ModuleRegistry.register(new SensorModule());
        ModuleRegistry.register(new EnvironmentModule());
        ModuleRegistry.register(new ItemSelectorModule());
        ModuleRegistry.register(new PlayerInterfaceModule());
        ModuleRegistry.register(new PeripheralRackModule());
        ModuleRegistry.register(new PocketContainerModule());
        ModuleRegistry.register(new PocketMotionModule());
        ModuleRegistry.register(new TeleporterModule());
        ModuleRegistry.register(new ToolHostModule());
        ModuleRegistry.register(new TurtleUtilityModule());
        ModuleRegistry.register(new VanillaModule());
        ModuleRegistry.register(new AE2Module());
        ModuleRegistry.register(new PosteaCompatModule());
    }
}
