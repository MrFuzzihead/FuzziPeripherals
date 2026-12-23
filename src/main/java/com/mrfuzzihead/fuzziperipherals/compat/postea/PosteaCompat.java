package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.oredict.OreDictionary;

import com.gtnewhorizons.postea.api.BlockAccessCompat;
import com.gtnewhorizons.postea.api.BlockReplacementManager;
import com.gtnewhorizons.postea.api.IDExtenderCompat;
import com.gtnewhorizons.postea.api.ItemStackReplacementManager;
import com.gtnewhorizons.postea.api.TileEntityReplacementManager;
import com.gtnewhorizons.postea.api.VersionedReplacementManager;
import com.gtnewhorizons.postea.utility.BlockInfo;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.BlockKind;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.BlockRow;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.ItemKind;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.ItemRow;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.Target;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionContent;
import com.mrfuzzihead.fuzziperipherals.content.rack.TilePeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TicketMachineContent;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeChunkLoader;
import com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeFeeder;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.pocket.PocketUpgrades;

/** Postea-facing registration. Loaded only after the optional Postea mod is confirmed present. */
public final class PosteaCompat {

    private static final String[] CC_TURTLE_ITEM_NAMES = new String[] { "ComputerCraft:CC-Turtle",
        "ComputerCraft:CC-TurtleExpanded", "ComputerCraft:CC-TurtleAdvanced" };
    private static final String CC_POCKET_ITEM_NAME = "ComputerCraft:pocketComputer";
    private static volatile LegacyRuntimeContext installedRuntime;

    private PosteaCompat() {}

    static LegacyRuntimeContext runtimeForTests() {
        return installedRuntime;
    }

    public static String install(boolean verbose) {
        LegacyRuntimeContext runtime = new LegacyRuntimeContext();
        installedRuntime = runtime;
        Set<String> loadedModIds = new HashSet<>();
        for (LegacySource source : LegacySource.values()) {
            for (String modId : source.getModIds()) {
                if (Loader.isModLoaded(modId)) {
                    loadedModIds.add(modId);
                }
            }
        }
        EnumSet<LegacySource> skippedSources = EnumSet.noneOf(LegacySource.class);
        StringBuilder skippedSummary = new StringBuilder();
        for (LegacySource source : LegacySource.values()) {
            if (source.isPresent(loadedModIds)) {
                skippedSources.add(source);
                if (skippedSummary.length() > 0) {
                    skippedSummary.append(", ");
                }
                skippedSummary.append(source.name());
                FuzziPeripherals.LOG
                    .info("Postea migration: {} is still loaded; its legacy mappings are skipped", source.name());
            }
        }

        int blockMappings = registerBlockMappings(runtime, skippedSources, verbose);
        registerRackDescriptors(runtime, skippedSources, verbose);
        int itemMappings = registerItemMappings(runtime, skippedSources, verbose);
        registerComputerCraftResolvers(runtime);

        Map<Integer, Integer> turtleMappings = activeTurtleMappings(skippedSources);
        Map<Integer, Integer> pocketMappings = activePocketMappings(skippedSources);
        if (!turtleMappings.isEmpty() || !pocketMappings.isEmpty()) {
            VersionedReplacementManager
                .register(new LegacyUpgradeTransformer(turtleMappings, pocketMappings, runtime, verbose));
            if (verbose) {
                FuzziPeripherals.LOG.info(
                    "Postea migration: registered versioned upgrade transformer ({} turtle, {} pocket ids)",
                    turtleMappings.size(),
                    pocketMappings.size());
            }
        }

        String skipped = skippedSummary.toString();
        String summary = blockMappings + " block mappings, "
            + itemMappings
            + " item mappings, "
            + turtleMappings.size()
            + " turtle upgrade ids, "
            + pocketMappings.size()
            + " pocket upgrade ids"
            + (skipped.isEmpty() ? "" : "; skipped source(s): " + skipped);
        PosteaCompatReport
            .update(summary, blockMappings, itemMappings, turtleMappings.size(), pocketMappings.size(), skipped);
        return summary;
    }

    private static int registerBlockMappings(LegacyRuntimeContext runtime, Set<LegacySource> skippedSources,
        boolean verbose) {
        int registered = 0;
        for (final BlockRow row : LegacyMappingTable.blocksExcluding(skippedSources)) {
            final Block targetBlock = targetBlock(row.target);
            final String targetTileId = targetTileId(row.target);
            if (targetBlock == null || targetTileId == null) {
                verbose(verbose, "Postea migration: target content is not registered for {}", row.oldName);
                continue;
            }
            BlockReplacementManager
                .registerIDResolver(row.oldName, id -> runtime.registerLegacyBlockId(row.oldName, id));
            BlockReplacementManager.ignoreMissingMapping(row.oldName);
            ItemStackReplacementManager.ignoreMissingMapping(row.oldName);
            final LegacyRuntimeContext ctx = runtime;
            TileEntityReplacementManager.tileEntityTransformer(
                row.oldTileId,
                (tag, world, chunk) -> transformTileEntity(row, targetBlock, targetTileId, ctx, tag, chunk, verbose));
            registered++;
        }
        return registered;
    }

    private static int registerItemMappings(LegacyRuntimeContext runtime, Set<LegacySource> skippedSources,
        boolean verbose) {
        int registered = 0;
        for (final ItemRow row : LegacyMappingTable.itemsExcluding(skippedSources)) {
            if (row.kind == ItemKind.REPEATER_LINKER_PAYLOAD) {
                if (registerRepeaterLinkerHandler(runtime, row, verbose)) {
                    registered++;
                }
                continue;
            }
            if (!targetUpgradeAvailable(row.target)) {
                verbose(verbose, "Postea migration: target turtle upgrade is disabled for {}", row.oldName);
                continue;
            }
            final Item targetItem = targetItem(row.target);
            if (targetItem == null) {
                verbose(verbose, "Postea migration: target item is not registered for {}", row.oldName);
                continue;
            }
            final int targetMeta = row.preserveMeta ? OreDictionary.WILDCARD_VALUE : 0;
            final String oldName = row.oldName;
            if (row.kind == ItemKind.SIMPLE) {
                // Resolve the live target id per transform instead of using Postea's simple replacement cache.
                // That cache is only populated by FMLModIdMappingEvent, which FML can skip on world loads
                // without remapped ids (for example a freshly created test world), leaving mappings disabled.
                ItemStackReplacementManager.addTransformationHandler(oldName, (originalId, stackRoot) -> {
                    int currentId = Item.getIdFromItem(targetItem);
                    if (currentId <= 0) {
                        return false;
                    }
                    IDExtenderCompat.setItemStackID(stackRoot, currentId);
                    if (targetMeta != OreDictionary.WILDCARD_VALUE) {
                        stackRoot.setShort("Damage", (short) targetMeta);
                    }
                    return true;
                });
                runtime.registerTargetItem(oldName, targetItem, targetMeta, row.preserveMeta);
                ItemStackReplacementManager
                    .registerIDResolver(oldName, id -> runtime.registerLegacyItemId(oldName, id));
                ItemStackReplacementManager.ignoreMissingMapping(oldName);
                registered++;
            } else if (row.kind == ItemKind.TELEPORTER_T2_PAYLOAD) {
                final String teleporterTileId = targetTileId(Target.TELEPORTER);
                runtime.registerTargetItem(oldName, targetItem, 0, false);
                ItemStackReplacementManager
                    .registerIDResolver(oldName, id -> runtime.registerLegacyItemId(oldName, id));
                ItemStackReplacementManager.addTransformationHandler(oldName, (originalId, stackRoot) -> {
                    if (!LegacyNbt.convertTierTwoTeleporterItemPayload(stackRoot, teleporterTileId)) {
                        return false;
                    }
                    int currentId = Item.getIdFromItem(targetItem);
                    if (currentId <= 0) {
                        return false;
                    }
                    IDExtenderCompat.setItemStackID(stackRoot, currentId);
                    stackRoot.setShort("Damage", (short) 0);
                    verbose(verbose, "Postea migration: converted old teleporter T2 item");
                    return true;
                });
                ItemStackReplacementManager.ignoreMissingMapping(oldName);
                registered++;
            } else if (row.kind == ItemKind.RACK_SNAPSHOT) {
                final String rackTileId = targetTileId(Target.PERIPHERAL_RACK);
                runtime.registerTargetItem(oldName, targetItem, 0, false);
                ItemStackReplacementManager
                    .registerIDResolver(oldName, id -> runtime.registerLegacyItemId(oldName, id));
                ItemStackReplacementManager.addTransformationHandler(oldName, (originalId, stackRoot) -> {
                    LegacyNbt.Result result = LegacyNbt.convertPeripheralContainerItemPayload(
                        stackRoot,
                        runtime.rackModules(),
                        runtime.itemResolver(),
                        TilePeripheralRack.slotCount(),
                        rackTileId);
                    if (!result.succeeded()) {
                        warn("Postea migration: left old peripheral container item unchanged: {}", result.error);
                        return false;
                    }
                    int currentId = Item.getIdFromItem(targetItem);
                    if (currentId <= 0) {
                        return false;
                    }
                    IDExtenderCompat.setItemStackID(stackRoot, currentId);
                    stackRoot.setShort("Damage", (short) 0);
                    verbose(verbose, "Postea migration: converted old peripheral container item");
                    return true;
                });
                ItemStackReplacementManager.ignoreMissingMapping(oldName);
                registered++;
            }
        }
        return registered;
    }

    private static boolean registerRepeaterLinkerHandler(LegacyRuntimeContext runtime, ItemRow row, boolean verbose) {
        final Item linker = targetItem(Target.TELEPORTER_LINKER);
        if (linker == null) {
            verbose(verbose, "Postea migration: target teleporter linker item is not registered");
            return false;
        }
        ItemStackReplacementManager
            .addTransformationHandler(LegacyMappingTable.REPEATER_OLD_NAME, (originalId, stackRoot) -> {
                if (!LegacyNbt.convertRepeaterLinkerPayload(stackRoot)) {
                    return false;
                }
                int currentId = Item.getIdFromItem(linker);
                if (currentId <= 0) {
                    return false;
                }
                IDExtenderCompat.setItemStackID(stackRoot, currentId);
                stackRoot.setShort("Damage", (short) 0);
                verbose(verbose, "Postea migration: converted pending teleporter repeater into a Warp Linker");
                return true;
            });
        return true;
    }

    private static void registerRackDescriptors(LegacyRuntimeContext runtime, Set<LegacySource> skippedSources,
        boolean verbose) {
        if (skippedSources.contains(LegacySource.PERIPHERALS_PLUS_PLUS)) {
            return;
        }
        registerRackDescriptor(
            runtime,
            "PeripheralsPlusPlus:playerSensor",
            LegacyNbt.RackModuleKind.SENSOR,
            targetItem(Target.SENSOR),
            "playerSensor",
            verbose);
        registerRackDescriptor(
            runtime,
            "PeripheralsPlusPlus:environmentScanner",
            LegacyNbt.RackModuleKind.ENVIRONMENT_SENSOR,
            targetItem(Target.ENVIRONMENT_SENSOR),
            "environmentScanner",
            verbose);
        registerRackDescriptor(
            runtime,
            "PeripheralsPlusPlus:playerInterface",
            LegacyNbt.RackModuleKind.PLAYER_INTERFACE,
            targetItem(Target.PLAYER_INTERFACE),
            "playerInterfacePPP",
            verbose);
    }

    private static void registerRackDescriptor(LegacyRuntimeContext runtime, String legacyBlockName,
        LegacyNbt.RackModuleKind kind, Item item, String childTypeKey, boolean verbose) {
        if (item == null) {
            return;
        }
        ItemStack display = new ItemStack(item, 1, 0);
        if (!RackModules.isRegistered(display)) {
            verbose(verbose, "Postea migration: rack module provider missing for {}", legacyBlockName);
            return;
        }
        runtime.registerRackDescriptor(legacyBlockName, kind, display, childTypeKey);
    }

    private static void registerComputerCraftResolvers(LegacyRuntimeContext runtime) {
        for (final String name : CC_TURTLE_ITEM_NAMES) {
            ItemStackReplacementManager.registerIDResolver(name, id -> runtime.registerLegacyItemId(name, id));
            BlockReplacementManager.registerIDResolver(name, id -> runtime.registerLegacyBlockId(name, id));
        }
        ItemStackReplacementManager
            .registerIDResolver(CC_POCKET_ITEM_NAME, id -> runtime.registerLegacyItemId(CC_POCKET_ITEM_NAME, id));
    }

    private static Map<Integer, Integer> activeTurtleMappings(Set<LegacySource> skippedSources) {
        Set<Integer> occupiedOldIds = new HashSet<>();
        Set<Integer> availableTargetIds = new HashSet<>();
        for (Integer oldId : LegacyUpgradeIds.turtleTargets()
            .keySet()) {
            if (ComputerCraft.getTurtleUpgrade(oldId) != null) {
                occupiedOldIds.add(oldId);
            }
        }
        for (Integer newId : new HashSet<>(
            LegacyUpgradeIds.turtleTargets()
                .values())) {
            if (ComputerCraft.getTurtleUpgrade(newId) != null) {
                availableTargetIds.add(newId);
            }
        }
        return LegacyUpgradeIds.activeTurtleMappings(skippedSources, occupiedOldIds, availableTargetIds);
    }

    private static Map<Integer, Integer> activePocketMappings(Set<LegacySource> skippedSources) {
        Set<Integer> occupiedOldIds = new HashSet<>();
        Set<Integer> availableTargetIds = new HashSet<>();
        for (Integer oldId : LegacyUpgradeIds.pocketTargets()
            .keySet()) {
            if (PocketUpgrades.getUpgrade(oldId) != null) {
                occupiedOldIds.add(oldId);
            }
        }
        for (Integer newId : new HashSet<>(
            LegacyUpgradeIds.pocketTargets()
                .values())) {
            if (PocketUpgrades.getUpgrade(newId) != null) {
                availableTargetIds.add(newId);
            }
        }
        return LegacyUpgradeIds.activePocketMappings(skippedSources, occupiedOldIds, availableTargetIds);
    }

    private static BlockInfo transformTileEntity(BlockRow row, Block targetBlock, String targetTileId,
        LegacyRuntimeContext runtime, NBTTagCompound tag, Chunk chunk, boolean verbose) {
        try {
            Integer expectedBlockId = runtime.legacyBlockId(row.oldName);
            if (expectedBlockId == null) {
                return null;
            }
            int[] blockIdAndMeta = BlockAccessCompat.getBlockIDAndMetaAtTE(tag, chunk);
            if (blockIdAndMeta == null || blockIdAndMeta[0] != expectedBlockId.intValue()) {
                return null;
            }
            int oldMeta = blockIdAndMeta[1];
            int targetMeta;
            LegacyNbt.Result result;
            switch (row.kind) {
                case BARE_TILE:
                    if (oldMeta != 0) {
                        return null;
                    }
                    targetMeta = 0;
                    result = LegacyNbt.convertBareTile(tag, targetTileId);
                    break;
                case PIM_TILE:
                    if (oldMeta != 0 && oldMeta != 1) {
                        return null;
                    }
                    targetMeta = 0;
                    result = LegacyNbt.convertBareTile(tag, targetTileId);
                    break;
                case SELECTOR:
                    if (oldMeta < 0 || oldMeta > 11) {
                        return null;
                    }
                    targetMeta = oldMeta;
                    result = LegacyNbt.convertSelector(tag, runtime.itemResolver(), targetTileId);
                    break;
                case TICKET_MACHINE:
                    if (oldMeta < 0 || oldMeta > 3) {
                        return null;
                    }
                    targetMeta = LegacyNbt.ticketMachineMetadata(tag);
                    result = LegacyNbt.convertTicketMachine(tag, runtime.itemResolver(), targetTileId);
                    break;
                case TELEPORTER_T1:
                case TELEPORTER_T2:
                    if (oldMeta < 0 || oldMeta > 5) {
                        return null;
                    }
                    targetMeta = oldMeta;
                    result = LegacyNbt.convertTeleporter(tag, row.kind == BlockKind.TELEPORTER_T2, targetTileId);
                    break;
                case PLAYER_INTERFACE:
                    if (oldMeta != 0) {
                        return null;
                    }
                    targetMeta = 0;
                    result = LegacyNbt.convertPlayerInterface(tag, runtime.itemResolver(), targetTileId);
                    break;
                case PERIPHERAL_RACK:
                    if (oldMeta != 0) {
                        return null;
                    }
                    targetMeta = 0;
                    result = LegacyNbt.convertPeripheralRack(
                        tag,
                        runtime.rackModules(),
                        runtime.itemResolver(),
                        TilePeripheralRack.slotCount(),
                        targetTileId);
                    break;
                case ME_BRIDGE:
                    if (oldMeta != 0) {
                        return null;
                    }
                    targetMeta = 0;
                    result = LegacyNbt.convertMEBridge(tag, targetTileId);
                    break;
                default:
                    return null;
            }
            if (result == null || !result.succeeded()) {
                warn(
                    "Postea migration: left old {} block at {},{},{} unchanged: {}",
                    row.oldName,
                    tag.getInteger("x"),
                    tag.getInteger("y"),
                    tag.getInteger("z"),
                    result == null ? "no converter" : result.error);
                return null;
            }
            final NBTTagCompound converted = result.tag;
            verbose(
                verbose,
                "Postea migration: converting {} at {},{},{}",
                row.oldName,
                tag.getInteger("x"),
                tag.getInteger("y"),
                tag.getInteger("z"));
            return new BlockInfo(targetBlock, targetMeta, original -> converted);
        } catch (RuntimeException | LinkageError e) {
            warn("Postea migration: skipped old {} tile after error: {}", row.oldName, e.toString());
            FuzziPeripherals.LOG.error("Postea migration failed for {}", row.oldName, e);
            return null;
        }
    }

    static boolean targetUpgradeAvailable(Target target) {
        if (target == Target.FEEDER_CRAFTING) {
            return ComputerCraft.getTurtleUpgrade(TurtleUpgradeFeeder.UPGRADE_ID) != null;
        }
        if (target == Target.CHUNK_LOADER_CRAFTING) {
            return ComputerCraft.getTurtleUpgrade(TurtleUpgradeChunkLoader.UPGRADE_ID) != null;
        }
        return true;
    }

    static Block targetBlock(Target target) {
        switch (target) {
            case DEBUG_PERIPHERAL:
                return ContentRegistry.debugPeripheral;
            case SENSOR:
                return ContentRegistry.sensor;
            case ENVIRONMENT_SENSOR:
                return ContentRegistry.environmentSensor;
            case ITEM_SELECTOR:
                return ContentRegistry.itemSelector;
            case PLAYER_INTERFACE:
                return ContentRegistry.playerInterface;
            case PERIPHERAL_RACK:
                return ContentRegistry.peripheralRack;
            case TELEPORTER:
                return ContentRegistry.teleporter;
            case ME_BRIDGE:
                return ContentRegistry.meBridge;
            case TICKET_MACHINE:
                return TicketMachineContent.ticketMachine;
            default:
                return null;
        }
    }

    static String targetTileId(Target target) {
        switch (target) {
            case DEBUG_PERIPHERAL:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.DEBUG_PERIPHERAL_NAME;
            case SENSOR:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.SENSOR_NAME;
            case ENVIRONMENT_SENSOR:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.ENVIRONMENT_SENSOR_NAME;
            case ITEM_SELECTOR:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.ITEM_SELECTOR_NAME;
            case PLAYER_INTERFACE:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.PLAYER_INTERFACE_NAME;
            case PERIPHERAL_RACK:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.PERIPHERAL_RACK_NAME;
            case TELEPORTER:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.TELEPORTER_NAME;
            case ME_BRIDGE:
                return FuzziPeripherals.MODID + ":" + ContentRegistry.ME_BRIDGE_NAME;
            case TICKET_MACHINE:
                return FuzziPeripherals.MODID + ":" + TicketMachineContent.NAME;
            default:
                return null;
        }
    }

    static Item targetItem(Target target) {
        switch (target) {
            case COMPUTER_UPGRADE:
                return ContentRegistry.computerUpgrade;
            case TOOL_HOST:
                return ContentRegistry.toolHost;
            case PERMISSION_CARD:
                return ContentRegistry.permissionCard;
            case MOTION_DETECTOR:
                return PocketMotionContent.motionDetector;
            case GLASSES:
                return ContentRegistry.glasses;
            case WIRELESS_KEYBOARD:
                return ContentRegistry.wirelessKeyboard;
            case FEEDER_CRAFTING:
                return Items.wheat;
            case CHUNK_LOADER_CRAFTING:
                return Items.ender_pearl;
            case TELEPORTER_LINKER:
                return ContentRegistry.teleporterLinker;
            default:
                Block block = targetBlock(target);
                return block == null ? null : Item.getItemFromBlock(block);
        }
    }

    private static void verbose(boolean verbose, String message, Object... args) {
        if (verbose && Config.posteaMigrationVerboseLog) {
            FuzziPeripherals.LOG.info(message, args);
        }
    }

    private static void warn(String message, Object... args) {
        FuzziPeripherals.LOG.warn(message, args);
    }
}
