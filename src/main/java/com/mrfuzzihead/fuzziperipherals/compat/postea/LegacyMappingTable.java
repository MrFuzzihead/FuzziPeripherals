package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** Verified old-to-new migration matrix. Pure data: no live registries or Postea types are referenced here. */
final class LegacyMappingTable {

    enum Target {
        DEBUG_PERIPHERAL,
        SENSOR,
        ENVIRONMENT_SENSOR,
        ITEM_SELECTOR,
        PLAYER_INTERFACE,
        PERIPHERAL_RACK,
        TELEPORTER,
        ME_BRIDGE,
        TICKET_MACHINE,
        COMPUTER_UPGRADE,
        TOOL_HOST,
        PERMISSION_CARD,
        MOTION_DETECTOR,
        GLASSES,
        WIRELESS_KEYBOARD,
        FEEDER_CRAFTING,
        CHUNK_LOADER_CRAFTING,
        TELEPORTER_LINKER
    }

    enum BlockKind {
        BARE_TILE,
        PIM_TILE,
        SELECTOR,
        TICKET_MACHINE,
        TELEPORTER_T1,
        TELEPORTER_T2,
        PLAYER_INTERFACE,
        PERIPHERAL_RACK,
        ME_BRIDGE
    }

    enum ItemKind {
        SIMPLE,
        TELEPORTER_T2_PAYLOAD,
        RACK_SNAPSHOT,
        REPEATER_LINKER_PAYLOAD
    }

    static final class BlockRow {

        final LegacySource source;
        final String oldName;
        final String oldTileId;
        final Target target;
        final BlockKind kind;

        BlockRow(LegacySource source, String oldName, String oldTileId, Target target, BlockKind kind) {
            this.source = source;
            this.oldName = oldName;
            this.oldTileId = oldTileId;
            this.target = target;
            this.kind = kind;
        }
    }

    static final class ItemRow {

        final LegacySource source;
        final String oldName;
        final Target target;
        final ItemKind kind;
        final boolean preserveMeta;

        ItemRow(LegacySource source, String oldName, Target target, ItemKind kind, boolean preserveMeta) {
            this.source = source;
            this.oldName = oldName;
            this.target = target;
            this.kind = kind;
            this.preserveMeta = preserveMeta;
        }
    }

    static final String REPEATER_OLD_NAME = "minecraft:repeater";

    static final List<BlockRow> BLOCKS;
    static final List<ItemRow> ITEMS;

    static {
        List<BlockRow> blocks = new ArrayList<>();
        blocks.add(
            new BlockRow(
                LegacySource.CCTWEAKS,
                "cctweaks:debugBlock",
                "debugPeripheral",
                Target.DEBUG_PERIPHERAL,
                BlockKind.BARE_TILE));
        blocks.add(
            new BlockRow(
                LegacySource.OPENPERIPHERAL,
                "OpenPeripheral:sensor",
                "openperipheral_sensor",
                Target.SENSOR,
                BlockKind.BARE_TILE));
        blocks.add(
            new BlockRow(
                LegacySource.OPENPERIPHERAL,
                "OpenPeripheral:pim",
                "openperipheral_pim",
                Target.PLAYER_INTERFACE,
                BlockKind.PIM_TILE));
        blocks.add(
            new BlockRow(
                LegacySource.OPENPERIPHERAL,
                "OpenPeripheral:selector",
                "openperipheral_selector",
                Target.ITEM_SELECTOR,
                BlockKind.SELECTOR));
        blocks.add(
            new BlockRow(
                LegacySource.OPENPERIPHERAL,
                "OpenPeripheral:ticketmachine",
                "openperipheral_ticketmachine",
                Target.TICKET_MACHINE,
                BlockKind.TICKET_MACHINE));
        blocks.add(
            new BlockRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:playerSensor",
                "playerSensor",
                Target.SENSOR,
                BlockKind.BARE_TILE));
        blocks.add(
            new BlockRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:environmentScanner",
                "environmentScanner",
                Target.ENVIRONMENT_SENSOR,
                BlockKind.BARE_TILE));
        blocks.add(
            new BlockRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:teleporter",
                "teleporter",
                Target.TELEPORTER,
                BlockKind.TELEPORTER_T1));
        blocks.add(
            new BlockRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:teleporterT2",
                "teleporterT2",
                Target.TELEPORTER,
                BlockKind.TELEPORTER_T2));
        blocks.add(
            new BlockRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:playerInterface",
                "playerInterfacePPP",
                Target.PLAYER_INTERFACE,
                BlockKind.PLAYER_INTERFACE));
        blocks.add(
            new BlockRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:peripheralContainer",
                "peripheralContainer",
                Target.PERIPHERAL_RACK,
                BlockKind.PERIPHERAL_RACK));
        blocks.add(
            new BlockRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:meBridge",
                "meBridge",
                Target.ME_BRIDGE,
                BlockKind.ME_BRIDGE));
        BLOCKS = Collections.unmodifiableList(blocks);

        List<ItemRow> items = new ArrayList<>();
        addItem(items, LegacySource.CCTWEAKS, "cctweaks:debugBlock", Target.DEBUG_PERIPHERAL, false);
        addItem(items, LegacySource.CCTWEAKS, "cctweaks:computerUpgrade", Target.COMPUTER_UPGRADE, true);
        addItem(items, LegacySource.CCTWEAKS, "cctweaks:toolHost", Target.TOOL_HOST, true);
        addItem(items, LegacySource.OPENPERIPHERAL, "OpenPeripheral:sensor", Target.SENSOR, false);
        addItem(items, LegacySource.OPENPERIPHERAL, "OpenPeripheral:pim", Target.PLAYER_INTERFACE, false);
        addItem(items, LegacySource.OPENPERIPHERAL, "OpenPeripheral:selector", Target.ITEM_SELECTOR, true);
        addItem(items, LegacySource.OPENPERIPHERAL, "OpenPeripheral:ticketmachine", Target.TICKET_MACHINE, false);
        addItem(items, LegacySource.OPENPERIPHERAL, "OpenPeripheral:glasses", Target.GLASSES, true);
        addItem(items, LegacySource.OPENPERIPHERAL, "OpenPeripheral:keyboard", Target.WIRELESS_KEYBOARD, true);
        addItem(items, LegacySource.PERIPHERALS_PLUS_PLUS, "PeripheralsPlusPlus:playerSensor", Target.SENSOR, false);
        addItem(
            items,
            LegacySource.PERIPHERALS_PLUS_PLUS,
            "PeripheralsPlusPlus:environmentScanner",
            Target.ENVIRONMENT_SENSOR,
            false);
        addItem(items, LegacySource.PERIPHERALS_PLUS_PLUS, "PeripheralsPlusPlus:teleporter", Target.TELEPORTER, false);
        items.add(
            new ItemRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:teleporterT2",
                Target.TELEPORTER,
                ItemKind.TELEPORTER_T2_PAYLOAD,
                false));
        addItem(
            items,
            LegacySource.PERIPHERALS_PLUS_PLUS,
            "PeripheralsPlusPlus:playerInterface",
            Target.PLAYER_INTERFACE,
            false);
        items.add(
            new ItemRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                "PeripheralsPlusPlus:peripheralContainer",
                Target.PERIPHERAL_RACK,
                ItemKind.RACK_SNAPSHOT,
                false));
        addItem(items, LegacySource.PERIPHERALS_PLUS_PLUS, "PeripheralsPlusPlus:meBridge", Target.ME_BRIDGE, false);
        addItem(
            items,
            LegacySource.PERIPHERALS_PLUS_PLUS,
            "PeripheralsPlusPlus:permCard",
            Target.PERMISSION_CARD,
            true);
        addItem(
            items,
            LegacySource.PERIPHERALS_PLUS_PLUS,
            "PeripheralsPlusPlus:motionDetector",
            Target.MOTION_DETECTOR,
            true);
        addItem(
            items,
            LegacySource.PERIPHERALS_PLUS_PLUS,
            "PeripheralsPlusPlus:feederUpgrade",
            Target.FEEDER_CRAFTING,
            true);
        addItem(
            items,
            LegacySource.PERIPHERALS_PLUS_PLUS,
            "PeripheralsPlusPlus:chunkLoaderUpgrade",
            Target.CHUNK_LOADER_CRAFTING,
            true);
        items.add(
            new ItemRow(
                LegacySource.PERIPHERALS_PLUS_PLUS,
                REPEATER_OLD_NAME,
                Target.TELEPORTER_LINKER,
                ItemKind.REPEATER_LINKER_PAYLOAD,
                false));
        ITEMS = Collections.unmodifiableList(items);
    }

    private LegacyMappingTable() {}

    /** Rows that remain migratable when the given legacy source groups are still loaded. */
    static List<BlockRow> blocksExcluding(Set<LegacySource> skippedSources) {
        List<BlockRow> result = new ArrayList<>();
        for (BlockRow row : BLOCKS) {
            if (skippedSources != null && skippedSources.contains(row.source)) {
                continue;
            }
            result.add(row);
        }
        return result;
    }

    static List<ItemRow> itemsExcluding(Set<LegacySource> skippedSources) {
        List<ItemRow> result = new ArrayList<>();
        for (ItemRow row : ITEMS) {
            if (skippedSources != null && skippedSources.contains(row.source)) {
                continue;
            }
            result.add(row);
        }
        return result;
    }

    private static void addItem(List<ItemRow> items, LegacySource source, String oldName, Target target,
        boolean preserveMeta) {
        items.add(new ItemRow(source, oldName, target, ItemKind.SIMPLE, preserveMeta));
    }
}
