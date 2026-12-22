package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.RecipeIngredients;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerHostResolver;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputerApiFactory;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputers;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralTerminalService;
import com.mrfuzzihead.fuzziperipherals.content.neural.PeripheralBayModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.core.lua.lib.LuaEnvironment;

/** Neural module: Brain bauble item, Baubles slot/binding shell, neural API adapter, recipe and N2 host lifecycle. */
public final class NeuralModule implements IModule {

    @Override
    public String getId() {
        return "neural";
    }

    @Override
    public boolean canLoad() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        BaublesNeuralCompat.registerSlot();
        ContentRegistry.registerNeural();
        HeldBindings.registerBindable(ContentRegistry.neuralInterface);
        if (ContentRegistry.neuralDebugConnector != null) {
            com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands
                .registerOffhandPriority(ContentRegistry.neuralDebugConnector.getClass());
        }
        AdapterRegistry.register(new NeuralHostAdapter());
        registerNeuralControlModule();
        PeripheralBayModuleDefinition.register();
        NeuralLinkModuleDefinition.register();
        LuaEnvironment.instance.registerAPI(new NeuralComputerApiFactory());
        ComputerHostResolver.registerNeuralResolver(NeuralComputers::isExpected);
        NeuralHostManager.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new com.mrfuzzihead.fuzziperipherals.content.neural.MobNeuralHostEvents());
        NeuralNetwork.init();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        // The neural bay shares the rack's explicit detached-safe hardware provider set even when the rack module is
        // disabled. Registration is idempotent; all blocks exist by the init phase.
        PeripheralRackModule.registerModules();
        if (!Config.neuralCrafting || ContentRegistry.neuralInterface == null) {
            return;
        }
        registerNeuralInterfaceRecipe();
        registerModuleRecipes();
    }

    private static void registerNeuralInterfaceRecipe() {
        Item advancedComputerItem = Item.getItemFromBlock(ComputerCraft.Blocks.computer);
        if (advancedComputerItem == null) {
            return;
        }
        ItemStack advancedComputer = new ItemStack(advancedComputerItem, 1, 16384);
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                createRecipeOutput(ContentRegistry.neuralInterface),
                "GEG",
                "EAE",
                "GRG",
                'G',
                RecipeIngredients.ore("ingotGold", Items.gold_ingot),
                'E',
                RecipeIngredients.ore("enderPearl", Items.ender_pearl),
                'A',
                advancedComputer,
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone)));
    }

    static void registerModuleRecipes() {
        if (ContentRegistry.neuralControlChip == null || ContentRegistry.peripheralBay == null
            || ContentRegistry.neuralLink == null) {
            return;
        }
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                createRecipeOutput(ContentRegistry.neuralControlChip),
                "IRI",
                "RER",
                "IRI",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone),
                'E',
                RecipeIngredients.ore("enderPearl", Items.ender_pearl)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                createRecipeOutput(ContentRegistry.peripheralBay),
                "IRI",
                "GCG",
                "IRI",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone),
                'G',
                RecipeIngredients.ore("ingotGold", Items.gold_ingot),
                'C',
                RecipeIngredients.ore("chestWood", net.minecraft.init.Blocks.chest)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                createRecipeOutput(ContentRegistry.neuralLink),
                "IRI",
                "RDR",
                "IRI",
                'I',
                RecipeIngredients.ore("ingotIron", Items.iron_ingot),
                'R',
                RecipeIngredients.ore("dustRedstone", Items.redstone),
                'D',
                RecipeIngredients.ore("gemDiamond", Items.diamond)));
    }

    @Override
    public void serverStarting(cpw.mods.fml.common.event.FMLServerStartingEvent event) {
        NeuralHostManager.reset();
        NeuralTerminalService.reset();
        com.mrfuzzihead.fuzziperipherals.content.neural.NeuralMobTerminalService.reset();
    }

    @Override
    public void serverStopping(FMLServerStoppingEvent event) {
        NeuralHostManager.reset();
        NeuralTerminalService.reset();
        com.mrfuzzihead.fuzziperipherals.content.neural.NeuralMobTerminalService.reset();
        GlassesServerEvents.reset();
    }

    /** Register the built-in neural control module definition and adapter idempotently. */
    static void registerNeuralControlModule() {
        NeuralControlModuleDefinition.register();
    }

    /** Standard crafting must always produce a fresh unclaimed stack with no copied NBT/computer ID. */
    static ItemStack createRecipeOutput(Item neuralItem) {
        return new ItemStack(neuralItem);
    }
}
