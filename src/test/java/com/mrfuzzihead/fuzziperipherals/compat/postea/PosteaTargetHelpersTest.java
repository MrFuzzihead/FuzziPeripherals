package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.Target;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.debug.BlockDebugPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionContent;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TicketMachineContent;

class PosteaTargetHelpersTest {

    @BeforeEach
    void requirePosteaRuntime() {
        Assumptions.assumeTrue(posteaPresent(), "Postea is not on the test runtime classpath");
    }

    @Test
    void targetTileIdsCoverEveryBlockBackedTarget() throws Exception {
        Method tileId = PosteaCompat.class.getDeclaredMethod("targetTileId", Target.class);
        tileId.setAccessible(true);
        assertEquals(mod("debug_peripheral"), tileId.invoke(null, Target.DEBUG_PERIPHERAL));
        assertEquals(mod("sensor"), tileId.invoke(null, Target.SENSOR));
        assertEquals(mod("environment_sensor"), tileId.invoke(null, Target.ENVIRONMENT_SENSOR));
        assertEquals(mod("item_selector"), tileId.invoke(null, Target.ITEM_SELECTOR));
        assertEquals(mod("player_interface"), tileId.invoke(null, Target.PLAYER_INTERFACE));
        assertEquals(mod("peripheral_rack"), tileId.invoke(null, Target.PERIPHERAL_RACK));
        assertEquals(mod("teleporter"), tileId.invoke(null, Target.TELEPORTER));
        assertEquals(mod("me_bridge"), tileId.invoke(null, Target.ME_BRIDGE));
        assertEquals(mod(TicketMachineContent.NAME), tileId.invoke(null, Target.TICKET_MACHINE));
        assertNull(tileId.invoke(null, Target.COMPUTER_UPGRADE));
        assertNull(tileId.invoke(null, Target.TOOL_HOST));
        assertNull(tileId.invoke(null, Target.PERMISSION_CARD));
        assertNull(tileId.invoke(null, Target.MOTION_DETECTOR));
        assertNull(tileId.invoke(null, Target.GLASSES));
        assertNull(tileId.invoke(null, Target.WIRELESS_KEYBOARD));
        assertNull(tileId.invoke(null, Target.FEEDER_CRAFTING));
        assertNull(tileId.invoke(null, Target.CHUNK_LOADER_CRAFTING));
        assertNull(tileId.invoke(null, Target.TELEPORTER_LINKER));
    }

    @Test
    void targetBlockAndTargetItemSwitchesRequireRegisteredContent() throws Exception {
        Method targetBlock = PosteaCompat.class.getDeclaredMethod("targetBlock", Target.class);
        targetBlock.setAccessible(true);
        Method targetItem = PosteaCompat.class.getDeclaredMethod("targetItem", Target.class);
        targetItem.setAccessible(true);

        Block previousDebug = ContentRegistry.debugPeripheral;
        Block previousSensor = ContentRegistry.sensor;
        Block previousEnvironment = ContentRegistry.environmentSensor;
        Block previousSelector = ContentRegistry.itemSelector;
        Block previousPlayer = ContentRegistry.playerInterface;
        Block previousRack = ContentRegistry.peripheralRack;
        Block previousTeleporter = ContentRegistry.teleporter;
        Block previousMe = ContentRegistry.meBridge;
        Block previousTicket = TicketMachineContent.ticketMachine;
        Item previousComputerUpgrade = ContentRegistry.computerUpgrade;
        Item previousToolHost = ContentRegistry.toolHost;
        Item previousPermissionCard = ContentRegistry.permissionCard;
        Item previousMotionDetector = PocketMotionContent.motionDetector;
        Item previousGlasses = ContentRegistry.glasses;
        Item previousKeyboard = ContentRegistry.wirelessKeyboard;
        Item previousLinker = ContentRegistry.teleporterLinker;
        try {
            Block block = new BlockDebugPeripheral();
            ContentRegistry.debugPeripheral = block;
            ContentRegistry.sensor = block;
            ContentRegistry.environmentSensor = block;
            ContentRegistry.itemSelector = block;
            ContentRegistry.playerInterface = block;
            ContentRegistry.peripheralRack = block;
            ContentRegistry.teleporter = block;
            ContentRegistry.meBridge = block;
            TicketMachineContent.ticketMachine = block;
            assertEquals(block, targetBlock.invoke(null, Target.DEBUG_PERIPHERAL));
            assertEquals(block, targetBlock.invoke(null, Target.SENSOR));
            assertEquals(block, targetBlock.invoke(null, Target.ENVIRONMENT_SENSOR));
            assertEquals(block, targetBlock.invoke(null, Target.ITEM_SELECTOR));
            assertEquals(block, targetBlock.invoke(null, Target.PLAYER_INTERFACE));
            assertEquals(block, targetBlock.invoke(null, Target.PERIPHERAL_RACK));
            assertEquals(block, targetBlock.invoke(null, Target.TELEPORTER));
            assertEquals(block, targetBlock.invoke(null, Target.ME_BRIDGE));
            assertEquals(block, targetBlock.invoke(null, Target.TICKET_MACHINE));
            assertNull(targetBlock.invoke(null, Target.COMPUTER_UPGRADE));

            Item item = new Item();
            ContentRegistry.computerUpgrade = item;
            ContentRegistry.toolHost = item;
            ContentRegistry.permissionCard = item;
            PocketMotionContent.motionDetector = item;
            ContentRegistry.glasses = item;
            ContentRegistry.wirelessKeyboard = item;
            ContentRegistry.teleporterLinker = item;
            assertEquals(item, targetItem.invoke(null, Target.COMPUTER_UPGRADE));
            assertEquals(item, targetItem.invoke(null, Target.TOOL_HOST));
            assertEquals(item, targetItem.invoke(null, Target.PERMISSION_CARD));
            assertEquals(item, targetItem.invoke(null, Target.MOTION_DETECTOR));
            assertEquals(item, targetItem.invoke(null, Target.GLASSES));
            assertEquals(item, targetItem.invoke(null, Target.WIRELESS_KEYBOARD));
            assertEquals(item, targetItem.invoke(null, Target.TELEPORTER_LINKER));
            assertNull(targetItem.invoke(null, Target.DEBUG_PERIPHERAL));
            assertNotNull(block);
        } finally {
            ContentRegistry.debugPeripheral = previousDebug;
            ContentRegistry.sensor = previousSensor;
            ContentRegistry.environmentSensor = previousEnvironment;
            ContentRegistry.itemSelector = previousSelector;
            ContentRegistry.playerInterface = previousPlayer;
            ContentRegistry.peripheralRack = previousRack;
            ContentRegistry.teleporter = previousTeleporter;
            ContentRegistry.meBridge = previousMe;
            TicketMachineContent.ticketMachine = previousTicket;
            ContentRegistry.computerUpgrade = previousComputerUpgrade;
            ContentRegistry.toolHost = previousToolHost;
            ContentRegistry.permissionCard = previousPermissionCard;
            PocketMotionContent.motionDetector = previousMotionDetector;
            ContentRegistry.glasses = previousGlasses;
            ContentRegistry.wirelessKeyboard = previousKeyboard;
            ContentRegistry.teleporterLinker = previousLinker;
        }
    }

    private static String mod(String name) {
        return FuzziPeripherals.MODID + ":" + name;
    }

    private static boolean posteaPresent() {
        try {
            Class.forName("com.gtnewhorizons.postea.api.BlockReplacementManager");
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
