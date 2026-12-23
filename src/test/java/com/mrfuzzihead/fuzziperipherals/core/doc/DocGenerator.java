package com.mrfuzzihead.fuzziperipherals.core.doc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.mrfuzzihead.fuzziperipherals.content.ae2.MEBridgeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieAlvearyAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieBreedingAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieFlowerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.binnie.BinnieMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftControllableAdapter;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.buildcraft.BuildCraftPipeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHAugmentableAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHFacingAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHInventoryAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHRedstoneAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHSecureAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHSidesAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.CoFHTransportAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalCacheAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalDuctAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalDynamoAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalLightAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalTankAdapter;
import com.mrfuzzihead.fuzziperipherals.content.cofh.ThermalTesseractAdapter;
import com.mrfuzzihead.fuzziperipherals.content.debug.DebugAdapter;
import com.mrfuzzihead.fuzziperipherals.content.environment.EnvironmentAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryAnalyzerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryBeeHousingAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryEngineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryFarmAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryMoistenerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryPoweredMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryRaintankAdapter;
import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryWorktableAdapter;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2BlastFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2CropAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2HeatSourceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2KineticSourceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2MachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2ReactorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ic2.IC2ReactorChamberAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoAnvilAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoDisenchanterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoEnchanterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoJukeboxAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrAutoSpawnerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrChronotyperAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrChunkLoaderAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrDeepStorageAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrEjectorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mfr.MfrHarvesterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.mystcraft.MystcraftWritingDeskAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkModuleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.PeripheralBayAdapter;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.rack.PeripheralRackAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftAnchorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftBoilerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftEngineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftHasCartAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftHasWorkAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftNeedsFuelAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftNeedsMaintenanceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftOvenAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftRockCrusherAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftRollingMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftSteamOvenAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftTemperatureAdapter;
import com.mrfuzzihead.fuzziperipherals.content.railcraft.RailcraftTurbineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.selector.ItemSelectorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.sensor.SensorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.TeleporterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAdvancedAlchemyFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAlchemyFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAlembicAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftArcaneBoreAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftArcaneEarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftArcaneFurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftAspectContainerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftBellowsAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftBrainJarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftCentrifugeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftCrucibleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftDeconstructionAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEnergizedNodeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaCrystalizerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaMirrorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaReservoirAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftEssentiaTransportAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftFertilityLampAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftFluxScrubberAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftFocalManipulatorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftGrowthLampAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftInfusionMatrixAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftInfusionPillarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftJarAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftMirrorAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftNodeAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftNodeConverterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftNodeStabilizerAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftResearchTableAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftThaumatoriumAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftTubeBufferAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftTubeFilterAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftTubeValveAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftVisRelayAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftWandPedestalAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftWardedAdapter;
import com.mrfuzzihead.fuzziperipherals.content.thaumcraft.ThaumcraftWardingStoneAdapter;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TicketMachineAdapter;
import com.mrfuzzihead.fuzziperipherals.content.tmechworks.TinkersDrawbridgeAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.MethodComposer;
import com.mrfuzzihead.fuzziperipherals.core.generic.BeaconAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.CoFHEnergyAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.ComparatorAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.DaylightSensorAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.FlowerPotAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.FluidAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.FurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergyConductorAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergySinkAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergySourceAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.IC2EnergyStorageAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.InventoryAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.JukeboxAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.MobSpawnerAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.NoteBlockAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.SignAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.SkullAdapter;

/**
 * Generates the Markdown reference from the same adapter metadata used by {@code getAdvancedMethodsData()}.
 *
 * <pre>
 * ./gradlew generateDocs
 * ./gradlew verifyDocs
 * </pre>
 *
 * <p>
 * The generator is deliberately a plain Java main class: it loads adapter classes, not a Forge world. That keeps the
 * docs buildable in CI without booting a server.
 * </p>
 */
public final class DocGenerator {

    private static final String GENERATED_HEADER = "<!-- Generated by ./gradlew generateDocs from @ScriptCallable metadata. Do not edit by hand. -->\n\n";

    private DocGenerator() {}

    public static void main(String[] args) throws Exception {
        boolean check = false;
        String output = "docs/reference";
        for (String arg : args) {
            if ("--check".equals(arg)) {
                check = true;
            } else {
                output = arg;
            }
        }

        Map<String, String> pages = generate();
        if (check) {
            verify(Paths.get(output), pages);
        } else {
            write(Paths.get(output), pages);
        }
    }

    public static Map<String, String> generate() {
        Map<String, String> pages = new LinkedHashMap<>();

        String inventoryPage = renderPage(
            "inventory",
            "ComputerCraft's native inventory peripheral, extended by FuzziPeripherals with search, sorting, slot metadata and adjacent-inventory pull/push helpers.",
            NativeSurfaces.INVENTORY,
            Collections.singletonList(compose(new InventoryAdapter())),
            Arrays.asList(
                "local chest = peripheral.wrap(\"left\")\n" + "for _, entry in ipairs(chest.find(\"stone\")) do\n"
                    + "  print(entry.slot, entry.item.displayName, entry.item.count)\n"
                    + "end\n"
                    + "print(\"stone:\", chest.count(\"minecraft:stone\"))\n"
                    + "print(\"pushed:\", chest.pushItem(\"east\", 1, 16))\n"
                    + "print(\"pulled:\", chest.pullItem(\"east\", 1, 16))"));
        inventoryPage = inventoryPage.replace(
            "## Runtime metadata",
            "## Item metadata\n\n"
                + "Item tables include OPCore-compatible `id`, `name`, `mod_id`, `display_name`, `raw_name`, "
                + "`qty`, `dmg`, `max_dmg`, `max_size` and `health_bar` keys, alongside the existing "
                + "`registryName`, `displayName`, `count`, `damage` and `maxStackSize` aliases.\n\n"
                + "Vanilla providers add `ench`, `enchanted_book`, `fluid_container`, `burn_time`, `ore_dict`, "
                + "`nbt_hash`, `tool_class`, `tool`, `armor`, `sword` and `potion` where applicable.\n\n"
                + "## Runtime metadata");
        pages.put("inventory.md", inventoryPage);

        pages.put(
            "fluid_storage.md",
            renderPage(
                "fluid_storage",
                "ComputerCraft's native fluid peripheral, extended by FuzziPeripherals with tank inspection and fill/drain helpers.",
                NativeSurfaces.FLUID_STORAGE,
                Collections.singletonList(compose(new FluidAdapter())),
                Arrays.asList(
                    "local tank = peripheral.wrap(\"right\")\n" + "for i, info in ipairs(tank.getTanks()) do\n"
                        + "  print(i, info.fluid, info.amount, info.capacity)\n"
                        + "end\n"
                        + "tank.fillTank(1, { name = \"water\", amount = 1000 })")));

        pages.put(
            "energy_storage.md",
            renderPage(
                "energy_storage",
                "ComputerCraft's native RF energy view, extended with optional CoFH side/per-tick methods and IC2 EU storage, sink, source and conductor information.",
                NativeSurfaces.ENERGY_STORAGE,
                Arrays.asList(
                    compose(new CoFHEnergyAdapter()),
                    compose(new IC2EnergyStorageAdapter()),
                    compose(new IC2EnergySinkAdapter()),
                    compose(new IC2EnergySourceAdapter()),
                    compose(new IC2EnergyConductorAdapter())),
                Arrays.asList(
                    "local cell = peripheral.wrap(\"left\")\n" + "print(cell.getEnergy(), cell.getEnergyCapacity())\n"
                        + "print(cell.getEnergyStored())\n"
                        + "local mfe = peripheral.wrap(\"right\")\n"
                        + "print(mfe.getEUStored(), mfe.getEUCapacity())\n"
                        + "print(mfe.getEUOutputPerTick())")));

        pages.put(
            "note_block.md",
            renderPage(
                "note_block",
                "Stateful access to the vanilla note block: stored note, block-derived instrument and vanilla playback. CC's speaker remains the arbitrary-sound surface.",
                null,
                Collections.singletonList(compose(new NoteBlockAdapter())),
                Arrays.asList(
                    "local note = peripheral.wrap(\"left\")\n" + "print(note.getInstrument(), note.getNote())\n"
                        + "note.setNote(12)\n"
                        + "print(note.playNote())")));

        String itemSelectorPage = renderPage(
            "item_selector",
            "A nine-slot display block with ghost-only slots, six Lua methods, full item-table metadata and a two-argument `slot_click` event. The block uses 12-direction orientation matching OpenPeripheral's old `BlockRotationMode.TWELVE_DIRECTIONS` order; the front/display face is local +Y. Enabled by default with `[item_selector] enabled=true` and `crafting=true`; the recipe is iron ingots, glass panes and redstone dust (`IGI / GSG / IGI`, ore dictionary `ingotIron`/`paneGlass`/`dustRedstone`). The legacy type alias is `openperipheral_selector`.",
            null,
            Collections.singletonList(compose(new ItemSelectorAdapter())),
            Arrays.asList(
                "local selector = peripheral.wrap(\"left\")\n"
                    + "print(selector.setSlot(1, { name = \"minecraft:stone\", count = 16 }))\n"
                    + "print(selector.setSlot(5, { id = \"minecraft:redstone\", dmg = 0 }))\n"
                    + "print(selector.getGridSize(), selector.getSlot(1).displayName)\n"
                    + "print(selector.getSlots()[5].qty)\n"
                    + "print(selector.getGridSize())\n"
                    + "selector.clear()"));
        itemSelectorPage = itemSelectorPage.replace(
            "## Runtime metadata",
            "## Behavior and events\n\n"
                + "All six methods are available: `getSlot(slot)` (item table or nil), `getSlots()` (sparse table keyed by "
                + "1-based slot number containing non-empty slots), `setSlot(slot[, item])` (returns true, copies the item and "
                + "normalizes stack size to 1, nil clears), `setSlots(items)` (returns true, replaces all nine slots; missing "
                + "entries clear, keys must be whole numbers 1-9, fractional or non-number keys are rejected), `clear()` "
                + "(returns true) and `getGridSize()` (0 empty, 1 for a single item in slot 1, 2 for 2x2 using slots "
                + "1/2/4/5, 3 for 3x3).\n\n"
                + "Item tables use the full inventory metadata schema: OpenPeripheral-compatible `id`, `name`, `mod_id`, "
                + "`display_name`, `raw_name`, `qty`, `dmg`, `max_dmg`, `max_size`, optional `health_bar`, plus current "
                + "aliases `registryName`, `displayName`, `count`, `damage` and `maxStackSize`. Input tables accept "
                + "`id`/`name`, `count`/`qty` and `damage`/`dmg`; `count` and `damage` take precedence when both are present.\n\n"
                + "The `slot_click` event sends two arguments: the 1-based slot number and the computer attachment/peripheral "
                + "name, for example `(\"slot_click\", 5, \"right\")`. Empty visible slots, sneak-clicks and clicks outside "
                + "visible slots do not fire it. Slots are display-only ghosts: stacks are defensively copied and forced to "
                + "count 1, the tile exposes no automation/`IInventory`, items are never consumed, and breaking the block "
                + "drops only the selector block. The GUI supports left/right set/clear, creative middle-click/pick-block "
                + "clone to cursor at max stack size, and deliberately blocks shift-click, drag and automation.\n\n"
                + "NBT reads both `Stack0`..`Stack8` and legacy `slot0`..`slot8` (canonical `StackN` preferred with fallback "
                + "for missing or malformed canonical keys), writes canonical `Stack0`..`Stack8` only, clears stale keys and "
                + "normalizes loaded stacks to count 1.\n\n"
                + "## Runtime metadata");
        pages.put("item_selector.md", itemSelectorPage);

        String playerInterfacePage = renderPage(
            "player_interface",
            "A combined remote player interface and local PIM plate. The block remains a native `inventory` while a player stands on it; `player_interface`, `player_inventory` and `pim` are additional types. Remote access is scoped by a permission card; local access emits player_on/player_off.",
            null,
            Collections.singletonList(compose(new PlayerInterfaceAdapter())),
            Arrays.asList(
                "local iface = peripheral.wrap(\"left\")\n" + "iface.setInputSide(\"north\")\n"
                    + "iface.setOutputSide(\"south\")\n"
                    + "print(iface.getStandingPlayer())\n"
                    + "local inv = iface.getPlayerInv(\"Alice\")\n"
                    + "print(inv.getSize())\n"
                    + "print(inv.getStackInSlot(1))\n"
                    + "print(inv.retrieveFromSlot(1, 1))"));
        playerInterfacePage = playerInterfacePage.replace(
            "## Runtime metadata",
            "## Player inventory object\n\n"
                + "The four `getPlayer*` methods return a scoped object with 1-based slots. Reads require `read`; "
                + "withdrawals require `withdraw`; deposits require `deposit`.\n\n"
                + "| Method | Returns | Description |\n"
                + "| --- | --- | --- |\n"
                + "| `getSize()` | `number` | Number of slots in this scope. |\n"
                + "| `getStackInSlot(slot)` | `table?` | Item table, or nil for an empty slot. |\n"
                + "| `getSlotType(slot)` | `string?` | Baubles type, or `armor`/`held` for equipment. |\n"
                + "| `retrieveFromSlot(slot, amount)` | `number` | Move from this scope to the configured output side; returns the moved count. |\n"
                + "| `push(sourceSlot, amount)` | `number` | Move from the configured input side into any valid slot; returns the moved count. |\n"
                + "| `pushToSlot(targetSlot, sourceSlot, amount)` | `number` | Move from one input slot into one target slot; returns the moved count. |\n\n"
                + "## Runtime metadata");
        pages.put("player_interface.md", playerInterfacePage);

        pages.put(
            "vanilla_adapters.md",
            renderPage(
                "vanilla_adapters",
                "Decorator-only adapters for vanilla signs, comparators, beacons, daylight sensors, mob spawners, jukeboxes, skulls and flower pots.",
                null,
                Arrays.asList(
                    compose(new SignAdapter()),
                    compose(new ComparatorAdapter()),
                    compose(new BeaconAdapter()),
                    compose(new DaylightSensorAdapter()),
                    compose(new MobSpawnerAdapter()),
                    compose(new JukeboxAdapter()),
                    compose(new SkullAdapter()),
                    compose(new FlowerPotAdapter())),
                Arrays.asList(
                    "local sign = peripheral.wrap(\"left\")\n" + "print(sign.getLines()[1])\n"
                        + "sign.setLine(1, \"Hello\")\n"
                        + "local comparator = peripheral.wrap(\"right\")\n"
                        + "print(comparator.getOutputSignal())")));

        pages.put(
            "teleporter.md",
            renderPage(
                "teleporter",
                "A physical teleporter anchor for turtles. Links are named destinations; the warp linker creates them and the upgrade item raises capacity from one to eight links.",
                null,
                Collections.singletonList(compose(new TeleporterAdapter())),
                Arrays.asList(
                    "local anchor = peripheral.wrap(\"left\")\n" + "for index, link in pairs(anchor.getLinks()) do\n"
                        + "  print(index, link.name, link.dim, link.x, link.y, link.z)\n"
                        + "end\n"
                        + "print(anchor.getTeleportCost(1))\n"
                        + "print(anchor.teleport(1))")));

        pages.put(
            "machine.md",
            renderPage(
                "machine",
                "A generic machine view. Vanilla furnace state, IC2 electric-machine progress/energy, induction heat and blast-furnace state are covered.",
                null,
                Arrays.asList(
                    compose(new FurnaceAdapter()),
                    compose(new IC2MachineAdapter()),
                    compose(new IC2BlastFurnaceAdapter())),
                Arrays.asList(
                    "local furnace = peripheral.wrap(\"back\")\n" + "print(furnace.getMachineType())\n"
                        + "print(\"running:\", furnace.isRunning())\n"
                        + "print(\"progress:\", furnace.getProgress() .. \"%\")")));

        pages.put(
            "reactor.md",
            renderPage(
                "reactor",
                "IC2 reactor heat, output, cooling and tick state. Reactor chambers expose validity and delegate the same view to their connected reactor.",
                null,
                Arrays.asList(compose(new IC2ReactorAdapter()), compose(new IC2ReactorChamberAdapter())),
                Arrays.asList(
                    "local reactor = peripheral.wrap(\"left\")\n"
                        + "print(reactor.getHeat(), reactor.getMaxHeat(), reactor.getEUOutput())\n"
                        + "print(\"active:\", reactor.isActive())")));

        pages.put(
            "crop.md",
            renderPage(
                "crop",
                "IC2 crop-tile statistics and crop-card metadata.",
                null,
                Collections.singletonList(compose(new IC2CropAdapter())),
                Arrays.asList(
                    "local crop = peripheral.wrap(\"left\")\n"
                        + "print(crop.getName(), crop.getSize(), crop.getGrowth())\n"
                        + "print(\"ready:\", crop.canBeHarvested())")));

        pages.put(
            "heat_source.md",
            renderPage(
                "heat_source",
                "IC2 heat-source capacity. The OpenPeripheral-compatible getMaxKineticEnergy(side) name is retained beside getMaxHeat(side).",
                null,
                Collections.singletonList(compose(new IC2HeatSourceAdapter())),
                Arrays.asList("local source = peripheral.wrap(\"left\")\n" + "print(source.getMaxHeat(\"north\"))")));

        pages.put(
            "kinetic_source.md",
            renderPage(
                "kinetic_source",
                "IC2 kinetic-source capacity.",
                null,
                Collections.singletonList(compose(new IC2KineticSourceAdapter())),
                Arrays.asList(
                    "local source = peripheral.wrap(\"left\")\n" + "print(source.getMaxKineticEnergy(\"up\"))")));

        String railcraftPage = renderPage(
            "railcraft",
            "Railcraft boiler fireboxes, steam turbines, ovens, rolling machines, rock crushers, steam engines, anchors and BuildCraft trigger interfaces. Sensor entity tables also gain cart metadata when the sensor metadata option is enabled.",
            null,
            Arrays.asList(
                compose(new RailcraftBoilerAdapter()),
                compose(new RailcraftTurbineAdapter()),
                compose(new RailcraftOvenAdapter()),
                compose(new RailcraftSteamOvenAdapter()),
                compose(new RailcraftRollingMachineAdapter()),
                compose(new RailcraftRockCrusherAdapter()),
                compose(new RailcraftEngineAdapter()),
                compose(new RailcraftAnchorAdapter()),
                compose(new RailcraftHasCartAdapter()),
                compose(new RailcraftHasWorkAdapter()),
                compose(new RailcraftNeedsFuelAdapter()),
                compose(new RailcraftNeedsMaintenanceAdapter()),
                compose(new RailcraftTemperatureAdapter())),
            Arrays.asList(
                "local firebox = peripheral.wrap(\"left\")\n"
                    + "print(firebox.isBurning(), firebox.getHeat(), firebox.getMaxHeat())\n"
                    + "local turbine = peripheral.wrap(\"right\")\n"
                    + "print(turbine.getTurbineOutput(), turbine.getTurbineRotorStatus())"));
        railcraftPage = railcraftPage.replace(
            "## Runtime metadata",
            "## Entity and item metadata\n\n"
                + "Railcraft cart providers add `energy_cart`, `explosive_cart`, `linkable_cart`, `liquid_cart`, "
                + "`painted_cart`, `refuelable_cart` and `routable_cart` to sensor entity tables. "
                + "Inventory item details add `boiler_fuel` for boiler fuels and `rail-ticket` for routing tickets.\n\n"
                + "The `hasCart` and `hasWork` trigger methods require BuildCraft; the other trigger methods load "
                + "whenever Railcraft is present.\n\n"
                + "## Runtime metadata");
        pages.put("railcraft.md", railcraftPage);

        pages.put(
            "ticket_machine.md",
            renderPage(
                "ticket_machine",
                "Railcraft routing-ticket machine. Paper and black ink are consumed; the owner is stamped into every ticket.",
                null,
                Collections.singletonList(compose(new TicketMachineAdapter())),
                Arrays.asList(
                    "local machine = peripheral.wrap(\"left\")\n" + "print(machine.getOwner())\n"
                        + "print(machine.createTicket(\"My Base\", 4))")));

        String thaumcraftPage = renderPage(
            "thaumcraft",
            "Thaumcraft aspect containers, essentia transport, nodes, jars, ovens, devices, infusion structures and related machine state. Sensor entity tables also gain read-only golem metadata.",
            null,
            Arrays.asList(
                compose(new ThaumcraftAdvancedAlchemyFurnaceAdapter()),
                compose(new ThaumcraftAlchemyFurnaceAdapter()),
                compose(new ThaumcraftAlembicAdapter()),
                compose(new ThaumcraftArcaneBoreAdapter()),
                compose(new ThaumcraftArcaneEarAdapter()),
                compose(new ThaumcraftArcaneFurnaceAdapter()),
                compose(new ThaumcraftAspectContainerAdapter()),
                compose(new ThaumcraftBellowsAdapter()),
                compose(new ThaumcraftBrainJarAdapter()),
                compose(new ThaumcraftCentrifugeAdapter()),
                compose(new ThaumcraftCrucibleAdapter()),
                compose(new ThaumcraftDeconstructionAdapter()),
                compose(new ThaumcraftEssentiaCrystalizerAdapter()),
                compose(new ThaumcraftEssentiaMirrorAdapter()),
                compose(new ThaumcraftEssentiaReservoirAdapter()),
                compose(new ThaumcraftEssentiaTransportAdapter()),
                compose(new ThaumcraftEnergizedNodeAdapter()),
                compose(new ThaumcraftFertilityLampAdapter()),
                compose(new ThaumcraftFluxScrubberAdapter()),
                compose(new ThaumcraftFocalManipulatorAdapter()),
                compose(new ThaumcraftGrowthLampAdapter()),
                compose(new ThaumcraftInfusionMatrixAdapter()),
                compose(new ThaumcraftInfusionPillarAdapter()),
                compose(new ThaumcraftJarAdapter()),
                compose(new ThaumcraftMirrorAdapter()),
                compose(new ThaumcraftNodeAdapter()),
                compose(new ThaumcraftNodeConverterAdapter()),
                compose(new ThaumcraftNodeStabilizerAdapter()),
                compose(new ThaumcraftResearchTableAdapter()),
                compose(new ThaumcraftThaumatoriumAdapter()),
                compose(new ThaumcraftTubeBufferAdapter()),
                compose(new ThaumcraftTubeFilterAdapter()),
                compose(new ThaumcraftTubeValveAdapter()),
                compose(new ThaumcraftWandPedestalAdapter()),
                compose(new ThaumcraftVisRelayAdapter()),
                compose(new ThaumcraftWardedAdapter()),
                compose(new ThaumcraftWardingStoneAdapter())),
            Arrays.asList(
                "local jar = peripheral.wrap(\"left\")\n" + "for _, aspect in ipairs(jar.getAspects()) do\n"
                    + "  print(aspect.tag, aspect.name, aspect.quantity)\n"
                    + "end\n"
                    + "print(jar.getAspectFilter(), jar.getAmount(), jar.getMaxAmount())",
                "local tube = peripheral.wrap(\"right\")\n"
                    + "print(tube.getEssentiaType(\"north\"), tube.getEssentiaAmount(\"north\"))\n"
                    + "print(tube.getSuctionType(\"north\"), tube.getSuctionAmount(\"north\"))"));
        thaumcraftPage = thaumcraftPage.replace(
            "## Runtime metadata",
            "## Entity and item metadata\n\n"
                + "Item details add `essentia_container`, `wand_focus`, `runic`, `goggles`, `wand`, `research_note` "
                + "and `thaumcraft_aspects` when the corresponding Thaumcraft interfaces or object-aspect registry provide data.\n\n"
                + "Sensor entity tables add a read-only `golem` table with type, owner, carry limits, carried item/fluid, "
                + "essentia, upgrades and colours.\n\n"
                + "## Runtime metadata");
        pages.put("thaumcraft.md", thaumcraftPage);

        String forestryPage = renderPage(
            "forestry",
            "Forestry bee-housing state, the OpenPeripheral-compatible breeding catalogue, powered-machine progress, analyzers, raintanks, worktables, farms and engines.",
            null,
            Arrays.asList(
                compose(new ForestryBeeHousingAdapter()),
                compose(new ForestryPoweredMachineAdapter()),
                compose(new ForestryAnalyzerAdapter()),
                compose(new ForestryMoistenerAdapter()),
                compose(new ForestryRaintankAdapter()),
                compose(new ForestryWorktableAdapter()),
                compose(new ForestryFarmAdapter()),
                compose(new ForestryEngineAdapter())),
            Arrays.asList(
                "local apiary = peripheral.wrap(\"left\")\n" + "print(apiary.canBreed(), apiary.breedingProgress())\n"
                    + "local queen = apiary.getQueen()\n"
                    + "if queen then print(queen.displayName, queen.isAnalyzed) end\n"
                    + "local centrifuge = peripheral.wrap(\"right\")\n"
                    + "print(centrifuge.getProgress(), centrifuge.getStoredEnergy())"));
        forestryPage = forestryPage.replace(
            "## Runtime metadata",
            "## Entity and item metadata\n\n"
                + "Inventory item details add `individual` for Forestry bees, princesses, drones, saplings, germlings and butterflies. "
                + "The table preserves the old `displayName`, `ident`, `isAnalyzed`, `isSecret`, `hasEffect`, living health and type-specific fields, "
                + "and adds active/inactive genome tables when the individual is analyzed.\n\n"
                + "Sensor entity tables add `bee` and `butterfly` tables with the individual data and entity-specific state.\n\n"
                + "## Runtime metadata");
        pages.put("forestry.md", forestryPage);

        String binniePage = renderPage(
            "binnie",
            "Binnie machine package/process/power/tank state, Botany flower and soil state, and structure-safe Extra Bees alveary state.",
            null,
            Arrays.asList(
                compose(new BinnieMachineAdapter()),
                compose(new BinnieBreedingAdapter()),
                compose(new BinnieFlowerAdapter()),
                compose(new BinnieAlvearyAdapter())),
            Arrays.asList(
                "local machine = peripheral.wrap(\"left\")\n"
                    + "print(machine.getPackageUID(), machine.getStoredEnergy())\n"
                    + "print(machine.getProcessProgress(), machine.getProcessTime())\n"
                    + "local flower = peripheral.wrap(\"right\")\n"
                    + "print(flower.getFlower(), flower.getSoilPH())"));
        binniePage = binniePage.replace(
            "## Runtime metadata",
            "## Entity and item metadata\n\n"
                + "Inventory item details add `individual` for Binnie flowers and Binnie genetic items that Forestry's registry does not expose directly, "
                + "`flowerGenome` for flower genome mutations, `serum` for gene/serum items, `wood` for Extra Trees plank types and "
                + "`comb`/`propolis`/`honey_drop` for Extra Bees products. Forestry/Forestry-style individual tables keep their existing shape.\n\n"
                + "## Runtime metadata");
        pages.put("binnie.md", binniePage);

        String cofhPage = renderPage(
            "cofh",
            "CoFH API inventory, facing, side configuration, redstone, security, augment and ender transport state.",
            null,
            Arrays.asList(
                compose(new CoFHInventoryAdapter()),
                compose(new CoFHFacingAdapter()),
                compose(new CoFHSidesAdapter()),
                compose(new CoFHRedstoneAdapter()),
                compose(new CoFHSecureAdapter()),
                compose(new CoFHAugmentableAdapter()),
                compose(new CoFHTransportAdapter())),
            Arrays.asList(
                "local machine = peripheral.wrap(\"left\")\n" + "print(machine.getFacing(), machine.getNumConfig(0))\n"
                    + "print(machine.getEnergyPerTick())\n"
                    + "local tesseract = peripheral.wrap(\"right\")\n"
                    + "print(tesseract.getFrequency(), tesseract.getChannelName())"));
        cofhPage = cofhPage.replace(
            "## Runtime metadata",
            "## Item metadata\n\n"
                + "Inventory item details add `energy_te`, `augumented`/`augmented`, `empowered`, `container` and `multi_mode` "
                + "when the corresponding CoFH item interfaces are present.\n\n"
                + "## Runtime metadata");
        pages.put("cofh.md", cofhPage);

        String thermalExpansionPage = renderPage(
            "thermal_expansion",
            "Thermal Expansion machine, dynamo, tesseract, cache, tank and light state.",
            null,
            Arrays.asList(
                compose(new ThermalMachineAdapter()),
                compose(new ThermalDynamoAdapter()),
                compose(new ThermalTesseractAdapter()),
                compose(new ThermalCacheAdapter()),
                compose(new ThermalTankAdapter()),
                compose(new ThermalLightAdapter())),
            Arrays.asList(
                "local machine = peripheral.wrap(\"left\")\n" + "print(machine.getProgress(), machine.getSpeed())\n"
                    + "local cache = peripheral.wrap(\"right\")\n"
                    + "print(cache.getStoredItem(), cache.getStoredCount(), cache.getCapacity())"));
        pages.put("thermal_expansion.md", thermalExpansionPage);

        String thermalDynamicsPage = renderPage(
            "thermal_dynamics",
            "Thermal Dynamics duct type, side connection, attachment and filter state.",
            null,
            Collections.singletonList(compose(new ThermalDuctAdapter())),
            Arrays.asList(
                "local duct = peripheral.wrap(\"left\")\n"
                    + "print(duct.getDuctType(), duct.getDuctName(), duct.getPathWeight())\n"
                    + "for _, attachment in ipairs(duct.getAttachments()) do\n"
                    + "  print(attachment.side, attachment.name, attachment.id)\n"
                    + "end"));
        pages.put("thermal_dynamics.md", thermalDynamicsPage);

        String buildcraftPage = renderPage(
            "buildcraft",
            "BuildCraft pipe type, wire, gate and pluggable state, machine work state and control modes, facade item metadata and robot metadata.",
            null,
            Arrays.asList(
                compose(new BuildCraftPipeAdapter()),
                compose(new BuildCraftMachineAdapter()),
                compose(new BuildCraftControllableAdapter())),
            Arrays.asList(
                "local pipe = peripheral.wrap(\"left\")\n"
                    + "print(pipe.getPipeType(), pipe.getPipeColor(), pipe.isPipeConnected(\"north\"))\n"
                    + "local quarry = peripheral.wrap(\"right\")\n"
                    + "print(quarry.hasWork(), quarry.getControlMode())"));
        buildcraftPage = buildcraftPage.replace(
            "## Runtime metadata",
            "## Item and entity metadata\n\n"
                + "Inventory item details add `facade` for BuildCraft facade items, including facade type and the represented block/meta list.\n\n"
                + "Sensor entity tables add `robot` for BuildCraft robots: id, energy, movement, inventory state, docking station and board.\n\n"
                + "## Runtime metadata");
        pages.put("buildcraft.md", buildcraftPage);

        pages.put(
            "mfr.md",
            renderPage(
                "mfr",
                "MineFactory Reloaded machine toggles, chunk loading, deep storage and Safari Net metadata.",
                null,
                Arrays.asList(
                    compose(new MfrAutoAnvilAdapter()),
                    compose(new MfrAutoDisenchanterAdapter()),
                    compose(new MfrAutoEnchanterAdapter()),
                    compose(new MfrAutoJukeboxAdapter()),
                    compose(new MfrAutoSpawnerAdapter()),
                    compose(new MfrChronotyperAdapter()),
                    compose(new MfrChunkLoaderAdapter()),
                    compose(new MfrEjectorAdapter()),
                    compose(new MfrHarvesterAdapter()),
                    compose(new MfrDeepStorageAdapter())),
                Arrays.asList(
                    "local anvil = peripheral.wrap(\"left\")\n" + "print(anvil.getRepairOnly())\n"
                        + "anvil.setRepairOnly(true)\n"
                        + "local storage = peripheral.wrap(\"right\")\n"
                        + "print(storage.getMaxStoredItems())")));

        pages.put(
            "mystcraft.md",
            renderPage(
                "mystcraft",
                "Mystcraft v2 writing desk, notebook Lua object, symbol page and linkbook metadata.",
                null,
                Collections.singletonList(compose(new MystcraftWritingDeskAdapter())),
                Arrays.asList(
                    "local desk = peripheral.wrap(\"left\")\n" + "print(desk.getMaxNotebookCount())\n"
                        + "local book = desk.getNotebook(1)\n"
                        + "print(book.getName(), book.getSlotCount())\n"
                        + "desk.writeSymbol(1, 1)")));

        pages.put(
            "tmechworks.md",
            renderPage(
                "tmechworks",
                "Tinkers' Mechworks drawbridge state.",
                null,
                Collections.singletonList(compose(new TinkersDrawbridgeAdapter())),
                Arrays.asList("local bridge = peripheral.wrap(\"left\")\nprint(bridge.hasExtended())")));

        pages.put(
            "debug_peripheral.md",
            renderPage(
                "debug_peripheral",
                "A development-only peripheral for checking provider/decorator resolution, adapter argument binding and runtime docs.",
                null,
                Collections.singletonList(compose(new DebugAdapter())),
                Arrays.asList(
                    "local p = peripheral.wrap(\"left\")\n" + "print(p.getSide())\n"
                        + "print(p.getDebugValue(\"test\"))")));

        String sensorPage = renderPage(
            "sensor",
            "A block or turtle sensor for entities, players and surrounding blocks. The same adapter backs the sensor turtle upgrade (id 402).",
            null,
            Collections.singletonList(compose(new SensorAdapter())),
            Arrays.asList(
                "local sensor = peripheral.wrap(\"left\")\n" + "for _, id in ipairs(sensor.getEntityIds(\"mob\")) do\n"
                    + "  local data = sensor.getEntityData(id, \"mob\")\n"
                    + "  print(data.name, data.distance, data.health)\n"
                    + "end\n"
                    + "for _, block in ipairs(sensor.sonicScan()) do\n"
                    + "  print(block.x, block.y, block.z, block.type, block.color)\n"
                    + "end"));
        sensorPage = sensorPage.replace(
            "## Runtime metadata",
            "## Entity metadata\n\n"
                + "Entity tables include `position`, `riddenBy` and `ridingEntity`, plus provider tables for "
                + "`item`, `painting`, `item_frame`, `bat`, `creeper`, `horse`, `living`, `pig`, `player`, "
                + "`sheep`, `tameable`, `villager`, `witch`, `wolf`, `zombie` and `boss` where applicable.\n\n"
                + "## Runtime metadata");
        pages.put("sensor.md", sensorPage);

        pages.put(
            "glasses_debug.md",
            renderPage(
                "glasses_debug",
                "Glasses host API shared by the hidden debug host, a fixed Computer and a Turtle. A Computer or Turtle also exposes the same methods as the per-computer `glasses` global.",
                null,
                Collections.singletonList(compose(new GlassesHostAdapter())),
                Arrays.asList(
                    "local host = peripheral.wrap(\"left\")\n" + "print(host.getGuid())\n"
                        + "local text = host.addText(8, 8, \"hello\", 0xFFFFFF)\n"
                        + "text.setText(\"updated\")\n"
                        + "host.sync()")));

        pages.put(
            "neural.md",
            renderPage(
                "neural",
                "Neural interface host API exposed as the per-computer `neural` global on an active item-hosted neural computer. N4 wires live owner, worn state, label, glasses link status and capabilities; linked neural computers expose the existing `glasses` API/HUD.",
                null,
                Collections.singletonList(compose(new NeuralHostAdapter())),
                Arrays.asList(
                    "print(neural.getComputerId(), neural.getOwner())\n" + "neural.setLabel(\"home\")\n"
                        + "print(neural.isBoundToGlasses(), neural.getBoundGlassesTerminal())\n"
                        + "local caps = neural.getCapabilities()\n"
                        + "print(caps.host, caps.computer, caps.glasses, caps.modules)")));

        String controlPage = renderPage(
            "neural_control",
            "Player- and mob-host Neural Control module returned by neural.getModule(\"fuzziperipherals:neural_control\") on an active worn neural interface or attached non-player mob host with a physical Neural Control Chip item installed in a stored module slot when enabled and allowed. Provides 54 fixed methods: read-only budget-free queries, safe player/mob actions, opt-out config-gated movement/combat/vitals/capability actions and advanced actions (default on) with strict validation, bounded action budget/cooldown and deterministic cleanup. Requires [neural] controlEnabled=true (opt-out default true) and an installed Neural Control Chip item.",
            null,
            Collections.singletonList(compose(new NeuralControlModuleAdapter())),
            Arrays.asList(
                "local control = neural.getModule(\"fuzziperipherals:neural_control\")\n" + "if control then\n"
                    + "    print(control.look(90, 15))\n"
                    + "    print(control.walk(1, 0, 0, 0.5))\n"
                    + "    print(control.swing())\n"
                    + "else\n"
                    + "    print(\"Neural Control module unavailable (install Neural Control Chip and keep [neural] controlEnabled=true)\")\n"
                    + "end"));
        controlPage = controlPage.replace(
            "## Runtime metadata",
            "## Access and behavior\n\n"
                + "Access the module object through `neural.getModule(\"fuzziperipherals:neural_control\")` on an active worn "
                + "neural interface or an attached non-player mob host with the physical Neural Control Chip item "
                + "(`fuzziperipherals:neural_control_chip`) installed in a stored module slot when enabled, allowed and "
                + "supported; `neural.listModules()` and `hasModule()` report availability. `controlEnabled` is "
                + "the opt-out master gate (default true); K2 requires the physical item and K3 extends single-host, owner-bound "
                + "implicit permission to attached mob hosts with no attach, lease or release method. Actions revalidate "
                + "config, owner, host, protection, range and line of sight where applicable on every call, share the "
                + "configured 20-tick action budget and cooldown, are audited when `neuralAuditLog` is enabled, and "
                + "fail cleanly after invalidation. Read-only ungated budget-free queries are `getHealth`, "
                + "`getPosition`, `getLook`, `getVelocity`, `getAttackTarget`, `getEquipment` (held/head/chest/"
                + "legs/feet), `getVehicle`, `isOnGround`, `isInWater`, `isBurning`, `isAlive` and "
                + "`isAIEnabled`. Safe actions are `look`, `launch`, `swing` (real entity attacks when "
                + "`controlSwingAttackEnabled` is true, default; animation only when false; entity-only, block "
                + "digging uses `dig`), `use` (player hosts perform real item/block/entity interaction when "
                + "`controlUseWorldInteractionEnabled` is true, default; mob hosts use capability handlers (food "
                + "consumption and bow release) when `controlMobUseEnabled` is true, default; unsupported mob items "
                + "reject clearly; returns `false` with an empty hand), `dig` (config-gated `controlDiggingEnabled`, "
                + "default true; server-side hardness/tool progress up to `controlDigMaxDuration`, arm-swing and "
                + "block-break progress broadcasts, tool durability, vanilla drops, protection/adventure/no-edit denial), "
                + "`stopDigging`, `walk` (horizontal only; `y` must be 0), `disableAI`, `enableAI` and read-only "
                + "budget-free `isWalking`. K5b opt-out groups default true: movement/steering "
                + "(`controlMovementControlEnabled`) adds `stop`, `jump`, `lookAt`, `follow`, `guard`, "
                + "`sneak`, `sprint`, `mount` and `dismount`; combat (`controlCombatControlEnabled`) adds "
                + "`attack`, `ignite` and `extinguish`; vitals (`controlVitalsEnabled`) adds self-only capped "
                + "`damage` and `heal` (max `controlVitalsMaxAmount`); capabilities (`controlCapabilitiesEnabled`) "
                + "adds `sit`, `love`, `endLove`, `setBaby`, `grow`, `shear`, `setAngry`, `setPowered` and "
                + "`setPersistent`. `follow` accepts a player name or entity id with `controlFollowMaxDistance`; "
                + "`guard` accepts a host-relative point plus radius or current-position radius up to "
                + "`controlGuardMaxRadius`. Config-gated advanced actions default on (opt-out): `teleport`, `explode` "
                + "(creeper host; drops the attached interface stack), `shoot` (skeleton/witch/ghast/snow golem potency "
                + "or blaze yaw/pitch), `propel` (minecart/boat), `setTarget`/`setAttackTarget` (player name or "
                + "relative coordinates), `setMovementTarget`, `setTurnAngle` and `toggleJumping`, with numeric bounds "
                + "`controlTeleportRange`, `controlShootMaxPotency`, `controlPropelMax` and `controlTargetRange`. "
                + "AI, look-helper, navigation, target, follow/guard, sneak/sprint, jumping and active dig/use overrides "
                + "are runtime-only transient state restored or stopped on explicit `enableAI` and on source/module "
                + "removal, unwear/detach, death, logout, dimension change, world unload, config disable and server stop; "
                + "vanilla-persisted capability/vitals/fire/mount effects are committed and not rolled back, and no AI "
                + "disable is persisted to entity/module NBT. Disabled or missing module entries remain inertly preserved "
                + "without auto-prune. K5b excludes external-mod capability registration (K6, hard-deferred), "
                + "cross-player control, remote input/chat, infection/swarm, chip variants and CC side-peripheral exposure.\n\n"
                + "## Runtime metadata");
        pages.put("neural_control.md", controlPage);

        String peripheralBayPage = renderPage(
            "neural_peripheral_bay",
            "Fixed-method Lua surface for the physical Peripheral Bay neural module returned by neural.getModule(\"fuzziperipherals:peripheral_bay\") on an active worn neural interface or attached mob host. Stores detached-safe peripheral hardware in the bay item's own NBT (`fuzziperipherals_bay` schema 1) and exposes `list()` and `wrap(selector)`.",
            null,
            Collections.singletonList(compose(new PeripheralBayAdapter())),
            Arrays.asList(
                "local bay = neural.getModule(\"fuzziperipherals:peripheral_bay\")\n" + "if bay then\n"
                    + "    for _, entry in ipairs(bay.list()) do\n"
                    + "        print(entry.index, entry.type, entry.name)\n"
                    + "    end\n"
                    + "    local sensor = bay.wrap(\"sensor\")\n"
                    + "    print(sensor.getRange())\n"
                    + "else\n"
                    + "    print(\"peripheral bay module unavailable (install a Peripheral Bay item)\")\n"
                    + "end"));
        peripheralBayPage = peripheralBayPage.replace(
            "## Runtime metadata",
            "## Access and behavior\n\n"
                + "Install the physical `peripheral_bay` item in a Neural Module Bay module slot. Bay hardware slots "
                + "accept existing block items explicitly registered with `RackModules`: debug peripheral, sensor, "
                + "environment sensor, player interface and wireless/ender modems when available. Monitors, printers, "
                + "computers, turtles, wired modems, disk drives and other unregistered, live-block or GUI hardware "
                + "are rejected. `list()` returns 1-based `index`, `type` and display `name` entries; `wrap(selector)` "
                + "accepts a 1-based index or peripheral type name and returns a typed wrapper object. Attach is "
                + "deduplicated per computer, wrappers become stale after hardware or bay removal, unwear or config "
                + "disable, contained hardware ticks only while the bay is installed and the neural host is active, "
                + "and detached tile NBT persists in the bay item. Removing the bay module returns the bay item with "
                + "all hardware stacks and tile NBT preserved; reinsertion restores them. Config: `[neural] "
                + "rackSlots` default 3 (range 1-6). K3 allows the bay on mob hosts through the same owner-bound "
                + "module runtime. K3 excludes chip variants, cross-player control and CC side-peripheral exposure; "
                + "no new global Lua API is added.\n\n"
                + "## Runtime metadata");
        pages.put("neural_peripheral_bay.md", peripheralBayPage);

        String neuralLinkPage = renderPage(
            "neural_link",
            "Fixed-method Lua surface for the physical Neural Link module returned by neural.getModule(\"fuzziperipherals:neural_link\") on an active worn player neural interface (controller) or attached mob host (endpoint). The module stores bounded reciprocal owner-only link records and enables the worn controller's Neural Links GUI and no-range remote mob terminal access.",
            null,
            Collections.singletonList(compose(new NeuralLinkModuleAdapter())),
            Arrays.asList(
                "local link = neural.getModule(\"fuzziperipherals:neural_link\")\n" + "if link then\n"
                    + "    print(link.getRole(), link.getLinkCount())\n"
                    + "else\n"
                    + "    print(\"Neural Link module unavailable (install a Neural Link Module item and keep [neural] linkEnabled=true)\")\n"
                    + "end"));
        neuralLinkPage = neuralLinkPage.replace(
            "## Runtime metadata",
            "## Access and behavior\n\n"
                + "Install the physical Neural Link Module item (`fuzziperipherals:neural_link`, module ID "
                + "`fuzziperipherals:neural_link`) in a stored module slot on **both** interfaces: a worn player "
                + "Neural Interface acts as the controller (`getRole()` returns `controller`, `getLinkCount()` returns "
                + "the stored controller link count), and an attached mob Neural Interface acts as the endpoint "
                + "(`getRole()` returns `endpoint`, `getLinkCount()` returns `1` while a reciprocal controller record is "
                + "stored or `0` otherwise). The module is available through `neural.getModule` only when the "
                + "physical item is installed, the host is active and owned by the wearer/owner, and core/adapters plus "
                + "`[neural] enabled` and `linkEnabled` are enabled; otherwise the module is absent and stale handles raise "
                + "`LuaException`. The fixed surface has only `getRole()` and `getLinkCount()` and adds no pairing, "
                + "unpairing or terminal-open Lua methods.\n\n"
                + "Owner-only pairing happens in the Neural Links GUI (id `54`, default key `L`, Controls -> "
                + "FuzziPeripherals -> Open Neural Links) while wearing an active owned player Neural Interface with "
                + "the module installed. The server-authoritative screen lists **Paired Hosts** (Ready/Unloaded/"
                + "Unavailable rows with Open/Unpair actions and pagination of 8 rows per page) and **Nearby Hosts** "
                + "(up to 8 owned, active, unlinked mob hosts within `linkPairRange` blocks, default `8.0`, range "
                + "`1.0-32.0`). Pairing requires an eligible, alive, loaded, same-dimension mob host controlled by the "
                + "owner, an active mob host computer, and a physical Neural Link Module installed on the mob endpoint; "
                + "out-of-range (greater than `linkPairRange` blocks), foreign-owner or full-capacity pairs are rejected "
                + "with chat feedback. `linkMaxEndpoints` (default `8`, range `1-32`) bounds stored controller links; "
                + "re-pairing the same mob replaces its existing link record. Pairing writes reciprocal schema-1 records "
                + "into each interface's module data, and unpairing clears the controller record and the loaded endpoint's "
                + "reciprocal record and closes any live link session.\n\n"
                + "Opening **Open** on a Ready paired host opens the mob host's existing mob terminal session through "
                + "`NeuralMobTerminalService` without requiring the debug connector and with no post-pair range limit. "
                + "The target must still be the owner's same-dimension loaded mob host with an active neural computer and "
                + "valid reciprocal link records; the debug `neural_debug_connector` path remains a separate debug-only "
                + "local opener limited to 8 blocks with the connector held and requires opt-in `[neural] debugConnectorEnabled=true` (default false, debugging only; disabled omits the item and denies old held connectors). Remote sessions are invalidated and closed "
                + "on module removal, interface unwear/detach, unpair, host death, host/chunk unload, owner logout or "
                + "dimension change, host/computer loss and `linkEnabled=false` (opt-out master gate, default `true`), "
                + "which also disables pairing/opening and makes the module unavailable. Config keys: `[neural] "
                + "linkEnabled` (default `true`), `linkMaxEndpoints` (default `8`, range `1-32`) and `linkPairRange` "
                + "(default `8.0`, range `1.0-32.0`). Excluded: sharing grants, cross-player access, player-to-player "
                + "remote access, multi-host/swarm leases and hybrid CC side-peripheral exposure.\n\n"
                + "## Runtime metadata");
        pages.put("neural_link.md", neuralLinkPage);

        pages.put(
            "environment_sensor.md",
            renderPage(
                "environment_sensor",
                "Biome, weather, light, dimension, moon and sleep information. The same adapter backs turtle upgrade 410.",
                null,
                Collections.singletonList(compose(new EnvironmentAdapter())),
                Arrays.asList(
                    "local env = peripheral.wrap(\"right\")\n"
                        + "print(env.getBiome(), env.getTemp(), env.getWeather())\n"
                        + "print(env.getSkyLight(), env.getBlockLight(), env.getDayLightLevel())")));

        pages.put(
            "peripheral_rack.md",
            renderPage(
                "peripheral_rack",
                "A block that stores peripheral block items and exposes them through a list and Lua wrapper.",
                null,
                Collections.singletonList(compose(new PeripheralRackAdapter())),
                Arrays.asList(
                    "local rack = peripheral.wrap(\"left\")\n" + "for _, module in ipairs(rack.list()) do\n"
                        + "  print(module.index, module.type)\n"
                        + "end\n"
                        + "local sensor = rack.wrap(1)\n"
                        + "print(sensor.listMethods and \"wrapped\" or \"wrapped\")")));
        pages.put("pocket_container.md", renderPocketContainerPage());
        pages.put("xp.md", renderXpPage());
        pages.put("compass.md", renderCompassPage());
        pages.put("sign_reader.md", renderSignReaderPage());
        pages.put("feeder.md", renderFeederPage());
        pages.put("gardener.md", renderGardenerPage());
        pages.put("dispenser.md", renderDispenserPage());
        pages.put("chunk_loader.md", renderChunkLoaderPage());
        pages.put(
            "me_bridge.md",
            renderPage(
                "me_bridge",
                "Applied Energistics 2 network access: stored items, crafting jobs, energy, storage cells and CPUs.",
                null,
                Collections.singletonList(compose(new MEBridgeAdapter())),
                Arrays.asList(
                    "local bridge = peripheral.wrap(\"left\")\n"
                        + "print(\"stored stone:\", bridge.getAvailableItemCount(\"minecraft:stone\"))\n"
                        + "for _, entry in ipairs(bridge.listItems()) do\n"
                        + "  print(entry.name, entry.amount)\n"
                        + "end\n"
                        + "print(\"moved:\", bridge.retrieve(\"minecraft:stone\", 16, \"south\"))")));

        pages.put("tool_manipulator.md", renderToolManipulatorPage());
        pages.put("ridable_turtle.md", renderRidableTurtlePage());
        pages.put("motion_detector.md", renderMotionDetectorPage());
        pages.put("index.md", renderIndex(pages));
        return pages;
    }

    private static ComposedAdapter compose(com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter adapter) {
        ComposedAdapter composed = MethodComposer.compose(adapter);
        for (MethodDoc method : composed.getDocs()) {
            if (method.getDescription() == null || method.getDescription()
                .trim()
                .isEmpty()) {
                throw new IllegalStateException(
                    "Missing @ScriptCallable description: " + composed.getSourceId() + "." + method.getName());
            }
            for (ArgDoc arg : method.getArgs()) {
                if (arg.getDescription() == null || arg.getDescription()
                    .trim()
                    .isEmpty()) {
                    throw new IllegalStateException(
                        "Missing @Arg description: " + composed
                            .getSourceId() + "." + method.getName() + "(" + arg.getName() + ")");
                }
            }
        }
        return composed;
    }

    private static String renderPage(String type, String summary, NativeSurface nativeSurface,
        List<ComposedAdapter> adapters, List<String> examples) {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# ")
            .append(type)
            .append("\n\n")
            .append(summary)
            .append("\n\n");

        List<NativeMethod> nativeMethods = nativeSurface == null ? Collections.emptyList() : nativeSurface.getMethods();
        int methodCount = nativeMethods.size();
        for (ComposedAdapter adapter : adapters) {
            methodCount += adapter.getDocs()
                .size();
        }
        out.append("**Methods:** ")
            .append(methodCount)
            .append("\n\n");

        if (nativeSurface != null) {
            out.append("## ComputerCraft native methods\n\n");
            out.append("These methods belong to ComputerCraft and are **not** redefined by FuzziPeripherals.\n\n");
            for (NativeMethod method : nativeMethods) {
                out.append("### `")
                    .append(method.getSignature())
                    .append("`\n\n")
                    .append(method.getDescription())
                    .append("\n\n")
                    .append("Returns: `")
                    .append(method.getReturns())
                    .append("`\n\n");
            }
        }

        out.append("## FuzziPeripherals methods\n\n");
        for (ComposedAdapter adapter : adapters) {
            out.append("Source adapter: `")
                .append(adapter.getSourceId())
                .append("`");
            if (adapter.getFeatureGroup() != null && !adapter.getFeatureGroup()
                .isEmpty()) {
                out.append(" · feature group `")
                    .append(adapter.getFeatureGroup())
                    .append("`");
            }
            out.append("\n\n");
            for (MethodDoc method : adapter.getDocs()) {
                renderMethod(out, method);
            }
        }

        if (!examples.isEmpty()) {
            out.append("## Example\n\n");
            for (String example : examples) {
                out.append("```lua\n")
                    .append(example)
                    .append("\n```\n\n");
            }
        }

        out.append("## Runtime metadata\n\n");
        out.append(
            "Every adapted peripheral also exposes `getAdvancedMethodsData()`, which returns the same method metadata as a Lua table. ")
            .append("See `/fuzzip/docs` in-game.\n");
        return out.toString();
    }

    private static void renderMethod(StringBuilder out, MethodDoc method) {
        StringBuilder signature = new StringBuilder(method.getName()).append('(');
        for (int i = 0; i < method.getArgs()
            .size(); i++) {
            if (i > 0) {
                signature.append(", ");
            }
            ArgDoc arg = method.getArgs()
                .get(i);
            signature.append(arg.getName());
            if (arg.isOptional()) {
                signature.append('?');
            }
        }
        signature.append(')');

        out.append("### `")
            .append(signature)
            .append("`\n\n")
            .append(method.getDescription())
            .append("\n\n");

        if (!method.getArgs()
            .isEmpty()) {
            out.append("| Argument | Type | Optional | Description |\n");
            out.append("| --- | --- | --- | --- |\n");
            for (ArgDoc arg : method.getArgs()) {
                out.append("| `")
                    .append(arg.getName())
                    .append("` | `")
                    .append(escape(arg.getType()))
                    .append("` | ")
                    .append(arg.isOptional() ? "yes" : "no")
                    .append(" | ")
                    .append(escape(arg.getDescription()))
                    .append(" |\n");
            }
            out.append('\n');
        }

        String returns = method.getReturnTypes()
            .isEmpty() ? "nothing"
                : method.getReturnTypes()
                    .stream()
                    .map(type -> "`" + type + "`")
                    .collect(Collectors.joining(", "));
        out.append("Returns: ")
            .append(returns)
            .append("\n\n");
    }

    private static String renderMotionDetectorPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# motion_detector\n\n");
        out.append(
            "A pocket-computer upgrade that reports movement, look changes and block interactions of the "
                + "player holding the pocket computer. It has no callable methods; use `os.pullEvent`.\n\n");
        out.append("**Methods:** 0\n\n");
        out.append("## Events\n\n");
        out.append("| Event | Arguments | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `locationChanged` | `dx`, `dy`, `dz` | Position delta since the previous sample. |\n");
        out.append("| `rotationChanged` | `yaw`, `pitch` | Current look angles. |\n");
        out.append("| `worldChanged` | `oldDimension`, `newDimension` | Holder changed dimension. |\n");
        out.append("| `blockHit` | none | Holder left-clicked a block. |\n");
        out.append("| `rightClick` | none | Holder right-clicked a block or air. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("while true do\n");
        out.append("  local event, a, b, c = os.pullEvent()\n");
        out.append("  if event == \"locationChanged\" then\n");
        out.append("    print(\"moved\", a, b, c)\n");
        out.append("  elseif event == \"rotationChanged\" then\n");
        out.append("    print(\"look\", a, b)\n");
        out.append("  end\n");
        out.append("end\n");
        out.append("```\n");
        return out.toString();
    }

    private static String renderRidableTurtlePage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# ridable_turtle\n\n");
        out.append(
            "The Ridable turtle upgrade spawns a mount entity beside the turtle. A player can ride it with "
                + "left-control or a stick/carrot-on-a-stick, or Lua can mount a nearby entity. Riders control "
                + "the turtle with W/A/D/S/X; the turtle remains the source of truth for position and direction.\n\n");
        out.append("**Methods:** 4\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `getEntity()` | `table` | Rider name, type and UUID, or an empty table. |\n");
        out.append("| `mountNearbyEntity()` | `boolean` | Mount the nearest living non-ridable entity. |\n");
        out.append("| `unmount()` | `boolean` | Dismount the current rider. |\n");
        out.append("| `up()` | `boolean` | Queue an ascent if the target is clear and fuel is available. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local ride = peripheral.find(\"ridable\")\n");
        out.append("print(ride.getEntity().name)\n");
        out.append("ride.mountNearbyEntity()\n");
        out.append("ride.up()\n");
        out.append("```\n\n");
        out.append(
            "Forward, up and down movements consume `turtle_upgrades.ridable_fuel` fuel units when the turtle "
                + "needs fuel. Movement is rejected when the target block is not air. The upgrade id is 421.\n");
        return out.toString();
    }

    private static String renderToolManipulatorPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# tool_manipulator\n\n");
        out.append(
            "The Manipulative turtle upgrade. It reuses the Tool Host's selected-item fake player but adds a programmable "
                + "right/left click surface. The first twelve methods are the CCTweaks-compatible contract.\n\n");
        out.append("**Methods:** 15\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `use(duration?, sneak?)` | `boolean, string...` | Right-click forward. |\n");
        out.append("| `useUp(duration?, sneak?)` | `boolean, string...` | Right-click upward. |\n");
        out.append("| `useDown(duration?, sneak?)` | `boolean, string...` | Right-click downward. |\n");
        out.append("| `canUse()` | `boolean` | Probe the forward target without acting. |\n");
        out.append("| `canUseUp()` | `boolean` | Probe the upward target without acting. |\n");
        out.append("| `canUseDown()` | `boolean` | Probe the downward target without acting. |\n");
        out.append("| `swing(sneak?)` | `boolean, string...` | Left-click forward. |\n");
        out.append("| `swingUp(sneak?)` | `boolean, string...` | Left-click upward. |\n");
        out.append("| `swingDown(sneak?)` | `boolean, string...` | Left-click downward. |\n");
        out.append("| `canSwing()` | `boolean` | Probe the forward target without acting. |\n");
        out.append("| `canSwingUp()` | `boolean` | Probe the upward target without acting. |\n");
        out.append("| `canSwingDown()` | `boolean` | Probe the downward target without acting. |\n");
        out.append(
            "| `getTarget()` | `table` | Inspect the forward block/entity, including protection and harvestability. |\n");
        out.append("| `getTargetUp()` | `table` | Inspect the upward target. |\n");
        out.append("| `getTargetDown()` | `table` | Inspect the downward target. |\n");
        out.append(
            "\nEntity targets add `entityType` (for example `minecraft:skeleton`), `mod`, `entityName` (the default type name), `displayName` (the current custom name), `customName`, and the full `class`. Block targets add `block`, `mod` and `displayName`.\n");
        out.append("\n## Example\n\n");
        out.append("```lua\n");
        out.append("local tool = peripheral.wrap(\"right\")\n");
        out.append("local target = tool.getTarget()\n");
        out.append("if target.type == \"block\" and not target.protected then\n");
        out.append("  print(tool.canSwing(), target.name, target.meta)\n");
        out.append("  print(tool.swing())\n");
        out.append("end\n");
        out.append("```\n\n");
        out.append(
            "`use` and `swing` return the CCTweaks tuple shape. `getTarget` is an additive inspection method, not a "
                + "replacement for `canUse`/`canSwing`.\n");
        return out.toString();
    }

    private static String renderXpPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# xp\n\n");
        out.append(
            "The XP turtle upgrade stores experience, collects nearby XP orbs and enchants the turtle's selected item. "
                + "Experience is stored in upgrade NBT and survives turtle movement and reboots.\n\n");
        out.append("**Methods:** 6\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append(
            "| `add(amount?)` | `number` | Consume experience bottles from the selected slot and add their XP. |\n");
        out.append("| `getXP()` | `number` | Total stored experience points. |\n");
        out.append("| `getLevels()` | `number` | Stored experience level. |\n");
        out.append("| `collect()` | `number` | Collect nearby XP orbs and return the amount gained. |\n");
        out.append("| `setAutoCollect(enabled?)` | `boolean` | Set or toggle automatic orb collection. |\n");
        out.append("| `enchant(levels)` | `boolean` | Spend levels to enchant the selected item. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local xp = peripheral.wrap(\"left\")\n");
        out.append("print(xp.getLevels(), xp.getXP())\n");
        out.append("print(\"collected\", xp.collect())\n");
        out.append("print(\"auto\", xp.setAutoCollect(true))\n");
        out.append("print(\"enchanted\", xp.enchant(3))\n");
        out.append("```\n\n");
        out.append(
            "The Shears upgrade is a tool-type upgrade and has no peripheral methods; it performs shears actions through "
                + "the normal turtle tool verbs.\n");
        return out.toString();
    }

    private static String renderPocketContainerPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# pocket_container\n\n");
        out.append(
            "The pocket peripheral container aggregates other pocket upgrades installed on the same pocket computer. "
                + "It is installed with a peripheral rack item, then additional pocket upgrades are combined into it.\n\n");
        out.append("**Methods:** 6\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `list()` | `table` | List contained peripheral modules. |\n");
        out.append("| `getContainedPeripherals()` | `table` | Legacy alias for `list()`. |\n");
        out.append("| `getTypes()` | `table` | List contained peripheral types. |\n");
        out.append("| `getCapacity()` | `number` | Maximum contained upgrade count. |\n");
        out.append("| `wrap(type)` | `object` | Wrap a contained peripheral by type. |\n");
        out.append("| `wrapPeripheral(type)` | `object` | Legacy alias for `wrap()`. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local pocket = peripheral.wrap(\"back\")\n");
        out.append("for _, module in ipairs(pocket.list()) do\n");
        out.append("  print(module.index, module.type)\n");
        out.append("end\n");
        out.append("local speaker = pocket.wrap(\"speaker\")\n");
        out.append("```\n");
        return out.toString();
    }

    private static String renderCompassPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# compass\n\n");
        out.append("The Compass turtle upgrade reports the turtle's current facing direction.\n\n");
        out.append("**Methods:** 1\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `getFacing()` | `string` | Turtle facing: north, south, east or west. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local compass = peripheral.wrap(\"left\")\n");
        out.append("print(compass.getFacing())\n");
        out.append("```\n");
        return out.toString();
    }

    private static String renderSignReaderPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# sign_reader\n\n");
        out.append(
            "The Sign Reader turtle upgrade reads the four lines of a sign in front of, above or below the turtle.\n\n");
        out.append("**Methods:** 3\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `read()` | `table` or `nil` | Read the sign ahead. |\n");
        out.append("| `readUp()` | `table` or `nil` | Read the sign above. |\n");
        out.append("| `readDown()` | `table` or `nil` | Read the sign below. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local reader = peripheral.wrap(\"left\")\n");
        out.append("for i, line in ipairs(reader.read() or {}) do\n");
        out.append("  print(i, line)\n");
        out.append("end\n");
        out.append("```\n");
        return out.toString();
    }

    private static String renderFeederPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# feeder\n\n");
        out.append(
            "The Feeder turtle upgrade feeds one eligible adult animal in the turtle's immediate area using the "
                + "selected slot. The animal must accept the selected item as food, and must not already be in love.\n\n");
        out.append("**Methods:** 1\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append(
            "| `feed()` | `boolean` | Feed one breeding animal in a 3x3x3 area and consume one selected item. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local feeder = peripheral.wrap(\"left\")\n");
        out.append("while feeder.feed() do end\n");
        out.append("```\n\n");
        out.append(
            "The Feeder does not scan or feed through a full pen in one call. Call `feed()` until it returns "
                + "`false`, or stop when the selected stack is empty.\n");
        return out.toString();
    }

    private static String renderGardenerPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# gardener\n\n");
        out.append(
            "The Gardener turtle upgrade reports growth and applies bonemeal to the block in front, above or below "
                + "the turtle. It does not till soil or harvest crops; those remain ComputerCraft Farming Turtle "
                + "actions.\n\n");
        out.append("**Methods:** 6\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `getGrowth()` | `number` | Growth percentage of the block in front. |\n");
        out.append("| `getGrowthUp()` | `number` | Growth percentage of the block above. |\n");
        out.append("| `getGrowthDown()` | `number` | Growth percentage of the block below. |\n");
        out.append("| `fertilize()` | `boolean` | Apply bonemeal to the block in front. |\n");
        out.append("| `fertilizeUp()` | `boolean` | Apply bonemeal to the block above. |\n");
        out.append("| `fertilizeDown()` | `boolean` | Apply bonemeal to the block below. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local garden = peripheral.wrap(\"right\")\n");
        out.append("print(\"growth\", garden.getGrowth())\n");
        out.append("print(\"grew\", garden.fertilize())\n");
        out.append("```\n\n");
        out.append(
            "Growth methods return `nil` for blocks that cannot grow. Fertilizing consumes one bonemeal from the "
                + "selected slot and returns `false` when the target is not growable or the selected item is not "
                + "bonemeal.\n");
        return out.toString();
    }

    private static String renderDispenserPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# dispenser\n\n");
        out.append(
            "The Flinging turtle upgrade invokes Minecraft's dispenser behavior registry. It can fire arrows, "
                + "fire charges, fireworks, eggs, snowballs, splash potions and experience bottles, equip armor, "
                + "place TNT or buckets, and use modded dispenser behaviors without needing a block target. "
                + "The peripheral type is `dispenser`; the legacy `flinging` type is also accepted.\n\n");
        out.append("**Methods:** 4\n\n");
        out.append("## Methods\n\n");
        out.append("| Method | Returns | Description |\n");
        out.append("| --- | --- | --- |\n");
        out.append("| `dispense([slot])` | `boolean` | Dispense one item in the turtle's facing direction. |\n");
        out.append("| `dispenseUp([slot])` | `boolean` | Dispense one item upward. |\n");
        out.append("| `dispenseDown([slot])` | `boolean` | Dispense one item downward. |\n");
        out.append(
            "| `canDispense([slot])` | `boolean` | Check whether the slot has a registered, allowed behavior. |\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local dispenser = peripheral.wrap(\"left\")\n");
        out.append("if dispenser.canDispense(2) then\n");
        out.append("  print(\"fired\", dispenser.dispense(2))\n");
        out.append("end\n");
        out.append("```\n\n");
        out.append(
            "Slots are 1-based and default to the selected slot. Items without a registered dispenser behavior "
                + "remain in the slot instead of being dropped. `turtle_upgrades.dispenser_allow_destructive` can "
                + "block TNT, fire charges, flint and steel and lava buckets.\n");
        return out.toString();
    }

    private static String renderChunkLoaderPage() {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# chunk_loader\n\n");
        out.append(
            "The Chunky turtle upgrade keeps a bounded square of chunks around the turtle loaded. It has no Lua "
                + "methods. The radius is controlled by `turtle_upgrades.chunk_loader_radius` and is clamped by "
                + "Forge's per-ticket chunk limit.\n\n");
        out.append("**Methods:** 0\n\n");
        out.append("## Lifecycle\n\n");
        out.append(
            "The ticket is reused while the turtle moves, re-targeted when it changes chunks, released when the "
                + "upgrade is removed, and adopted from a persisted ticket after a world reload. Tickets whose turtle "
                + "is gone are released after a short grace period.\n\n");
        out.append("## Example\n\n");
        out.append("```lua\n");
        out.append("local loader = peripheral.wrap(\"left\")\n");
        out.append("print(loader.getType())\n");
        out.append("```\n");
        return out.toString();
    }

    private static String renderIndex(Map<String, String> pages) {
        StringBuilder out = new StringBuilder(GENERATED_HEADER);
        out.append("# FuzziPeripherals Lua reference\n\n");
        out.append("This reference is generated from the same adapter metadata that drives `getAdvancedMethodsData()` ")
            .append("and `/fuzzip/docs`. ComputerCraft-owned methods are listed separately from add-on methods.\n\n");
        out.append("| Type | Page | Summary |\n");
        out.append("| --- | --- | --- |\n");
        out.append(
            "| `inventory` | [inventory](inventory.md) | Native inventory plus search, sorting, slot metadata and adjacent pull/push helpers. |\n");
        out.append(
            "| `fluid_storage` | [fluid_storage](fluid_storage.md) | Native fluid storage plus tank inspection and fill/drain helpers. |\n");
        out.append(
            "| `energy_storage` | [energy_storage](energy_storage.md) | Native RF plus optional CoFH side/per-tick and IC2 EU methods. |\n");
        out.append(
            "| `note_block` | [note_block](note_block.md) | Stateful vanilla note block access: note, instrument and playback. |\n");
        out.append(
            "| `item_selector` | [item_selector](item_selector.md) | Nine ghost display slots with 12-direction orientation, item-table metadata and two-argument `slot_click`. |\n");
        out.append(
            "| `machine` | [machine](machine.md) | Generic machine state; vanilla furnace and IC2 electric machines. |\n");
        out.append(
            "| `reactor` | [reactor](reactor.md) | IC2 reactor and chamber heat, output, cooling and tick state. |\n");
        out.append("| `crop` | [crop](crop.md) | IC2 crop-tile statistics and crop-card metadata. |\n");
        out.append("| `heat_source` | [heat_source](heat_source.md) | IC2 heat-source capacity. |\n");
        out.append("| `kinetic_source` | [kinetic_source](kinetic_source.md) | IC2 kinetic-source capacity. |\n");
        out.append(
            "| `teleporter` | [teleporter](teleporter.md) | Turtles, named links, fuel cost and link-capacity upgrade. |\n");
        out.append("| `xp` | [xp](xp.md) | Turtle XP collection, storage and enchanting. |\n");
        out.append(
            "| `peripheral_rack` | [peripheral_rack](peripheral_rack.md) | Module container with `list` and `wrap`. |\n");
        out.append("| `compass` | [compass](compass.md) | Turtle compass facing direction. |\n");
        out.append("| `sign_reader` | [sign_reader](sign_reader.md) | Forward, up and down sign reading. |\n");
        out.append("| `feeder` | [feeder](feeder.md) | Turtle animal breeding feed helper. |\n");
        out.append("| `gardener` | [gardener](gardener.md) | Turtle growth inspection and bonemeal application. |\n");
        out.append(
            "| `dispenser` | [dispenser](dispenser.md) | Vanilla dispenser behaviors, including arrows and fire charges. |\n");
        out.append(
            "| `chunk_loader` | [chunk_loader](chunk_loader.md) | Bounded, owner-validated chunk loading for a turtle. |\n");
        out.append(
            "| `me_bridge` | [me_bridge](me_bridge.md) | Applied Energistics 2 storage, crafting, energy and CPU access. |\n");
        out.append(
            "| `ticket_machine` | [ticket_machine](ticket_machine.md) | Railcraft routing tickets from paper and black ink. |\n");
        out.append(
            "| `vanilla_adapters` | [vanilla_adapters](vanilla_adapters.md) | Signs, beacons, comparators, daylight sensors, spawners, jukeboxes, skulls and flower pots. |\n");
        out.append(
            "| `player_interface` | [player_interface](player_interface.md) | Permission-card remote player scopes, side transfer and local PIM plate events. |\n");
        out.append(
            "| `sensor` | [sensor](sensor.md) | Entities, players and nearby blocks, with optional turtle reuse. |\n");
        out.append(
            "| `environment_sensor` | [environment_sensor](environment_sensor.md) | Biome, weather, light, dimension, moon and sleep checks. |\n");
        out.append(
            "| `tool_manipulator` | [tool_manipulator](tool_manipulator.md) | Programmable right/left clicks with the turtle\'s selected item. |\n");
        out.append(
            "| `neural` | [neural](neural.md) | Neural interface host identity, label, worn/glasses status and capabilities. |\n");
        out.append(
            "| `neural_control` | [neural_control](neural_control.md) | Neural Control module queries, movement/steering, combat/vitals, capabilities and host-control actions. |\n");
        out.append(
            "| `neural_peripheral_bay` | [neural_peripheral_bay](neural_peripheral_bay.md) | Physical Peripheral Bay module hardware `list`/`wrap` surface. |\n");
        out.append(
            "| `neural_link` | [neural_link](neural_link.md) | Physical Neural Link module controller/endpoint role and link-count surface for owner-only remote mob hosts. |\n");
        out.append(
            "| `debug_peripheral` | [debug_peripheral](debug_peripheral.md) | Development peripheral used by the Phase 1 tests. |\n");
        out.append(
            "| `glasses_debug` | [glasses_debug](glasses_debug.md) | Development-only glasses host used for surface, widget and world-space tests. |\n");
        out.append(
            "| `motion_detector` | [motion_detector](motion_detector.md) | Event-only pocket motion detector; no fixed methods. |\n");
        out.append(
            "| `pocket_container` | [pocket_container](pocket_container.md) | Pocket peripheral container `list`/`wrap` surface. |\n");
        out.append(
            "| `ridable_turtle` | [ridable_turtle](ridable_turtle.md) | Ridable turtle mount and movement surface. |\n");
        out.append(
            "| `railcraft` | [railcraft](railcraft.md) | Railcraft boiler, turbine, machine, anchor, trigger and metadata adapters. |\n");
        out.append(
            "| `forestry` | [forestry](forestry.md) | Forestry bee housing, machines, analyzer, farm, engine and entity metadata. |\n");
        out.append(
            "| `binnie` | [binnie](binnie.md) | Binnie genetics, machines, alveary, botany and Extra Trees adapters. |\n");
        out.append(
            "| `thaumcraft` | [thaumcraft](thaumcraft.md) | Thaumcraft aspect, essentia, node, device, item and golem adapters. |\n");
        out.append(
            "| `buildcraft` | [buildcraft](buildcraft.md) | BuildCraft pipe, gate, machine, facade and robot adapters. |\n");
        out.append("| `cofh` | [cofh](cofh.md) | CoFH inventory, tile, security, augment and transport adapters. |\n");
        out.append(
            "| `thermal_expansion` | [thermal_expansion](thermal_expansion.md) | Thermal Expansion machine, dynamo, tesseract, cache, tank and light adapters. |\n");
        out.append(
            "| `thermal_dynamics` | [thermal_dynamics](thermal_dynamics.md) | Thermal Dynamics ducts and attachments. |\n");
        out.append(
            "| `mfr` | [mfr](mfr.md) | MineFactory Reloaded machine, chunk loader, deep storage and Safari Net adapters. |\n");
        out.append(
            "| `mystcraft` | [mystcraft](mystcraft.md) | Mystcraft v2 writing desk, notebook and book/page metadata adapters. |\n");
        out.append(
            "| `tmechworks` | [tmechworks](tmechworks.md) | Tinkers' Mechworks drawbridge extension/state adapter. |\n");
        for (String pageName : new java.util.TreeSet<>(pages.keySet())) {
            if (pageName.equals("index.md")) {
                continue;
            }
            String type = pageName.substring(0, pageName.length() - ".md".length());
            if (!out.toString()
                .contains("](" + pageName + ")")) {
                out.append("| `")
                    .append(type)
                    .append("` | [")
                    .append(pageName)
                    .append("](")
                    .append(pageName)
                    .append(") | Generated peripheral reference page. |\n");
            }
        }
        out.append("\n## Wrapping and discovery\n\n");
        out.append(
            "`peripheral.wrap(side)` returns a table containing the peripheral's Lua methods. It does **not** add ")
            .append("`getType` or `getName` to that table. Use the `peripheral` API for type and name discovery:\n\n");
        out.append("```lua\n");
        out.append("local chest = peripheral.wrap(\"left\")\n");
        out.append("print(peripheral.getType(chest))          -- inventory\n");
        out.append("print(peripheral.getType(\"left\"))         -- inventory\n");
        out.append("print(peripheral.hasType(chest, \"inventory\"))\n");
        out.append("print(peripheral.getName(chest))          -- left\n");
        out.append("```\n\n");
        out.append(
            "`chest.getInventoryName()`, `chest.find(...)` and the other add-on methods are real methods and appear on the wrapped table.\n\n");
        out.append("## Runtime docs\n\n");
        out.append(
            "Every adapted peripheral exposes `getAdvancedMethodsData()`. The `/fuzzip` mount provides `/fuzzip/docs` ")
            .append("for the peripheral on a chosen side.\n");
        return out.toString();
    }

    private static String escape(String value) {
        return value == null ? ""
            : value.replace("|", "\\|")
                .replace("\n", " ");
    }

    private static void write(Path root, Map<String, String> pages) throws IOException {
        Files.createDirectories(root);
        for (Map.Entry<String, String> page : pages.entrySet()) {
            Files.write(
                root.resolve(page.getKey()),
                page.getValue()
                    .getBytes(StandardCharsets.UTF_8));
        }
        System.out.println("Wrote " + pages.size() + " reference page(s) to " + root.toAbsolutePath());
    }

    private static void verify(Path root, Map<String, String> pages) throws IOException {
        List<String> problems = new ArrayList<>();
        for (Map.Entry<String, String> page : pages.entrySet()) {
            Path file = root.resolve(page.getKey());
            if (!Files.isRegularFile(file)) {
                problems.add("missing " + file);
                continue;
            }
            String actual = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (!actual.equals(page.getValue())) {
                problems.add("stale " + file);
            }
        }

        if (Files.isDirectory(root)) {
            List<String> expected = new ArrayList<>(pages.keySet());
            for (Path file : Files.list(root)
                .filter(
                    path -> path.getFileName()
                        .toString()
                        .endsWith(".md"))
                .collect(Collectors.toList())) {
                if (!expected.contains(
                    file.getFileName()
                        .toString())) {
                    problems.add("unexpected " + file);
                }
            }
        }

        if (!problems.isEmpty()) {
            for (String problem : problems) {
                System.err.println(problem);
            }
            throw new IllegalStateException(
                "Reference docs are stale. Run ./gradlew generateDocs and commit the result.");
        }
        System.out.println("Reference docs are up to date (" + pages.size() + " page(s)).");
    }
}
