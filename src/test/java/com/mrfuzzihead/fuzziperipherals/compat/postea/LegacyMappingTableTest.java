package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.BlockKind;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.BlockRow;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.ItemKind;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.ItemRow;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.Target;

class LegacyMappingTableTest {

    @Test
    void everyBlockRowHasUniqueNamesAndTileIds() {
        assertEquals(12, LegacyMappingTable.BLOCKS.size());
        Set<String> names = new HashSet<>();
        Set<String> tileIds = new HashSet<>();
        for (BlockRow row : LegacyMappingTable.BLOCKS) {
            assertNotNull(row.source);
            assertTrue(names.add(row.oldName), row.oldName);
            assertTrue(tileIds.add(row.oldTileId), row.oldTileId);
            assertNotNull(row.target);
            assertNotNull(row.kind);
        }
    }

    @Test
    void blockMatrixCoversAllAuditedTargetBlocks() {
        assertBlock("cctweaks:debugBlock", "debugPeripheral", Target.DEBUG_PERIPHERAL, BlockKind.BARE_TILE);
        assertBlock("OpenPeripheral:sensor", "openperipheral_sensor", Target.SENSOR, BlockKind.BARE_TILE);
        assertBlock("OpenPeripheral:pim", "openperipheral_pim", Target.PLAYER_INTERFACE, BlockKind.PIM_TILE);
        assertBlock("OpenPeripheral:selector", "openperipheral_selector", Target.ITEM_SELECTOR, BlockKind.SELECTOR);
        assertBlock(
            "OpenPeripheral:ticketmachine",
            "openperipheral_ticketmachine",
            Target.TICKET_MACHINE,
            BlockKind.TICKET_MACHINE);
        assertBlock("PeripheralsPlusPlus:playerSensor", "playerSensor", Target.SENSOR, BlockKind.BARE_TILE);
        assertBlock(
            "PeripheralsPlusPlus:environmentScanner",
            "environmentScanner",
            Target.ENVIRONMENT_SENSOR,
            BlockKind.BARE_TILE);
        assertBlock("PeripheralsPlusPlus:teleporter", "teleporter", Target.TELEPORTER, BlockKind.TELEPORTER_T1);
        assertBlock("PeripheralsPlusPlus:teleporterT2", "teleporterT2", Target.TELEPORTER, BlockKind.TELEPORTER_T2);
        assertBlock(
            "PeripheralsPlusPlus:playerInterface",
            "playerInterfacePPP",
            Target.PLAYER_INTERFACE,
            BlockKind.PLAYER_INTERFACE);
        assertBlock(
            "PeripheralsPlusPlus:peripheralContainer",
            "peripheralContainer",
            Target.PERIPHERAL_RACK,
            BlockKind.PERIPHERAL_RACK);
        assertBlock("PeripheralsPlusPlus:meBridge", "meBridge", Target.ME_BRIDGE, BlockKind.ME_BRIDGE);
    }

    @Test
    void itemMatrixCoversAllSafeConversionsAndRejectsWrongDropTargets() {
        assertEquals(21, LegacyMappingTable.ITEMS.size());
        Set<String> names = new HashSet<>();
        for (ItemRow row : LegacyMappingTable.ITEMS) {
            assertTrue(names.add(row.oldName), row.oldName);
            assertNotNull(row.target);
            assertNotNull(row.kind);
        }
        assertItem("cctweaks:debugBlock", Target.DEBUG_PERIPHERAL, ItemKind.SIMPLE, false);
        assertItem("cctweaks:computerUpgrade", Target.COMPUTER_UPGRADE, ItemKind.SIMPLE, true);
        assertItem("cctweaks:toolHost", Target.TOOL_HOST, ItemKind.SIMPLE, true);
        assertItem("OpenPeripheral:sensor", Target.SENSOR, ItemKind.SIMPLE, false);
        assertItem("OpenPeripheral:pim", Target.PLAYER_INTERFACE, ItemKind.SIMPLE, false);
        assertItem("OpenPeripheral:selector", Target.ITEM_SELECTOR, ItemKind.SIMPLE, true);
        assertItem("OpenPeripheral:ticketmachine", Target.TICKET_MACHINE, ItemKind.SIMPLE, false);
        assertItem("OpenPeripheral:glasses", Target.GLASSES, ItemKind.SIMPLE, true);
        assertItem("OpenPeripheral:keyboard", Target.WIRELESS_KEYBOARD, ItemKind.SIMPLE, true);
        assertItem("PeripheralsPlusPlus:playerSensor", Target.SENSOR, ItemKind.SIMPLE, false);
        assertItem("PeripheralsPlusPlus:environmentScanner", Target.ENVIRONMENT_SENSOR, ItemKind.SIMPLE, false);
        assertItem("PeripheralsPlusPlus:teleporter", Target.TELEPORTER, ItemKind.SIMPLE, false);
        assertItem("PeripheralsPlusPlus:teleporterT2", Target.TELEPORTER, ItemKind.TELEPORTER_T2_PAYLOAD, false);
        assertItem("PeripheralsPlusPlus:playerInterface", Target.PLAYER_INTERFACE, ItemKind.SIMPLE, false);
        assertItem("PeripheralsPlusPlus:peripheralContainer", Target.PERIPHERAL_RACK, ItemKind.RACK_SNAPSHOT, false);
        assertItem("PeripheralsPlusPlus:meBridge", Target.ME_BRIDGE, ItemKind.SIMPLE, false);
        assertItem("PeripheralsPlusPlus:permCard", Target.PERMISSION_CARD, ItemKind.SIMPLE, true);
        assertItem("PeripheralsPlusPlus:motionDetector", Target.MOTION_DETECTOR, ItemKind.SIMPLE, true);
        assertItem("PeripheralsPlusPlus:feederUpgrade", Target.FEEDER_CRAFTING, ItemKind.SIMPLE, true);
        assertItem("PeripheralsPlusPlus:chunkLoaderUpgrade", Target.CHUNK_LOADER_CRAFTING, ItemKind.SIMPLE, true);
        assertItem("minecraft:repeater", Target.TELEPORTER_LINKER, ItemKind.REPEATER_LINKER_PAYLOAD, false);
    }

    @Test
    void droppedAndDeferredContentHasNoMappingRows() {
        Set<String> names = new HashSet<>();
        for (BlockRow row : LegacyMappingTable.BLOCKS) {
            names.add(row.oldName);
        }
        for (ItemRow row : LegacyMappingTable.ITEMS) {
            names.add(row.oldName);
        }
        String[] unmapped = new String[] { "PeripheralsPlusPlus:chatBox", "PeripheralsPlusPlus:aiChatBox",
            "PeripheralsPlusPlus:rfCharger", "PeripheralsPlusPlus:oreDictionary", "PeripheralsPlusPlus:beeAnalyzer",
            "PeripheralsPlusPlus:treeAnalyzer", "PeripheralsPlusPlus:butterflyAnalyzer", "PeripheralsPlusPlus:speaker",
            "PeripheralsPlusPlus:antenna", "PeripheralsPlusPlus:noteBlock", "PeripheralsPlusPlus:turtle",
            "PeripheralsPlusPlus:timeSensor", "PeripheralsPlusPlus:interactiveSorter",
            "PeripheralsPlusPlus:resupplyStation", "PeripheralsPlusPlus:dummyBlock", "OpenPeripheral:glassesbridge",
            "OpenPeripheral:peripheralproxy", "OpenPeripheral:generic" };
        for (String old : unmapped) {
            assertFalse(names.contains(old), old + " must stay unmapped");
        }
    }

    @Test
    void activeRowsExcludeLoadedSourceGroupsIndividuallyAndTogether() {
        assertEquals(
            12,
            LegacyMappingTable.blocksExcluding(null)
                .size());
        assertEquals(
            21,
            LegacyMappingTable.itemsExcluding(null)
                .size());
        assertEquals(
            11,
            LegacyMappingTable.blocksExcluding(java.util.EnumSet.of(LegacySource.CCTWEAKS))
                .size());
        assertEquals(
            18,
            LegacyMappingTable.itemsExcluding(java.util.EnumSet.of(LegacySource.CCTWEAKS))
                .size());
        assertEquals(
            8,
            LegacyMappingTable.blocksExcluding(java.util.EnumSet.of(LegacySource.OPENPERIPHERAL))
                .size());
        assertEquals(
            15,
            LegacyMappingTable.itemsExcluding(java.util.EnumSet.of(LegacySource.OPENPERIPHERAL))
                .size());
        assertEquals(
            5,
            LegacyMappingTable.blocksExcluding(java.util.EnumSet.of(LegacySource.PERIPHERALS_PLUS_PLUS))
                .size());
        assertEquals(
            9,
            LegacyMappingTable.itemsExcluding(java.util.EnumSet.of(LegacySource.PERIPHERALS_PLUS_PLUS))
                .size());
        assertEquals(
            0,
            LegacyMappingTable.blocksExcluding(java.util.EnumSet.allOf(LegacySource.class))
                .size());
        assertEquals(
            0,
            LegacyMappingTable.itemsExcluding(java.util.EnumSet.allOf(LegacySource.class))
                .size());
    }

    private static void assertBlock(String oldName, String oldTileId, Target target, BlockKind kind) {
        for (BlockRow row : LegacyMappingTable.BLOCKS) {
            if (row.oldName.equals(oldName)) {
                assertEquals(oldTileId, row.oldTileId);
                assertEquals(target, row.target);
                assertEquals(kind, row.kind);
                return;
            }
        }
        throw new AssertionError("missing block row " + oldName);
    }

    private static void assertItem(String oldName, Target target, ItemKind kind, boolean preserveMeta) {
        for (ItemRow row : LegacyMappingTable.ITEMS) {
            if (row.oldName.equals(oldName)) {
                assertEquals(target, row.target);
                assertEquals(kind, row.kind);
                assertEquals(preserveMeta, row.preserveMeta);
                return;
            }
        }
        throw new AssertionError("missing item row " + oldName);
    }
}
