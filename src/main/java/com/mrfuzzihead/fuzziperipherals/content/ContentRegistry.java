package com.mrfuzzihead.fuzziperipherals.content;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.ae2.BlockMEBridge;
import com.mrfuzzihead.fuzziperipherals.content.ae2.TileMEBridge;
import com.mrfuzzihead.fuzziperipherals.content.debug.BlockDebugPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.debug.TileDebugPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.environment.BlockEnvironmentSensor;
import com.mrfuzzihead.fuzziperipherals.content.environment.TileEnvironmentSensor;
import com.mrfuzzihead.fuzziperipherals.content.glasses.BlockGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemWirelessKeyboard;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralModule;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleItems;
import com.mrfuzzihead.fuzziperipherals.content.player.BlockPlayerInterface;
import com.mrfuzzihead.fuzziperipherals.content.player.ItemPermissionCard;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceTile;
import com.mrfuzzihead.fuzziperipherals.content.rack.BlockPeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.rack.TilePeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.selector.BlockItemSelector;
import com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector;
import com.mrfuzzihead.fuzziperipherals.content.sensor.BlockSensor;
import com.mrfuzzihead.fuzziperipherals.content.sensor.TileSensor;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.BlockTeleporter;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.ItemTeleporterLinker;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.ItemTeleporterUpgrade;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.TileTeleporter;
import com.mrfuzzihead.fuzziperipherals.content.tool.ItemToolHost;
import com.mrfuzzihead.fuzziperipherals.content.upgrade.ItemComputerUpgrade;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Block and tile registration. Registry names are stable from the first release.
 */
public final class ContentRegistry {

    public static final String DEBUG_PERIPHERAL_NAME = "debug_peripheral";
    public static final String SENSOR_NAME = "sensor";
    public static final String ENVIRONMENT_SENSOR_NAME = "environment_sensor";
    public static final String ITEM_SELECTOR_NAME = "item_selector";
    public static final String PLAYER_INTERFACE_NAME = "player_interface";
    public static final String PERIPHERAL_RACK_NAME = "peripheral_rack";
    public static final String TELEPORTER_NAME = "teleporter";
    public static final String ME_BRIDGE_NAME = "me_bridge";
    public static final String GLASSES_NAME = "glasses";
    public static final String GLASSES_DEBUG_HOST_NAME = "glasses_debug_host";
    public static final String NEURAL_INTERFACE_NAME = "neural_interface";
    public static final String NEURAL_DEBUG_CONNECTOR_NAME = "neural_debug_connector";
    public static final String NEURAL_CONTROL_CHIP_NAME = NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME;
    public static final String PERIPHERAL_BAY_NAME = NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME;
    public static final String NEURAL_LINK_NAME = NeuralModuleItems.NEURAL_LINK_ITEM_NAME;

    public static Block debugPeripheral;
    public static Block sensor;
    public static Block environmentSensor;
    public static Block itemSelector;
    public static Block playerInterface;
    public static Block peripheralRack;
    public static Item computerUpgrade;
    public static Item toolHost;
    public static Item permissionCard;
    public static Block teleporter;
    public static Item teleporterLinker;
    public static Item teleporterUpgrade;
    public static Block meBridge;
    public static Item glasses;
    public static Item wirelessKeyboard;
    public static Block glassesDebugHost;
    public static Item neuralInterface;
    public static Item neuralDebugConnector;
    public static Item neuralControlChip;
    public static Item peripheralBay;
    public static Item neuralLink;

    private ContentRegistry() {}

    public static void registerGlasses() {
        if (glasses == null) {
            glasses = createGlassesItem();
            GameRegistry.registerItem(glasses, GLASSES_NAME);
        }
        if (wirelessKeyboard == null) {
            wirelessKeyboard = new ItemWirelessKeyboard();
            GameRegistry.registerItem(wirelessKeyboard, "wireless_keyboard");
        }
        if (Config.glassesDebugHostEnabled && glassesDebugHost == null) {
            glassesDebugHost = new BlockGlassesDebugHost();
            GameRegistry.registerBlock(glassesDebugHost, GLASSES_DEBUG_HOST_NAME);
            GameRegistry
                .registerTileEntity(TileGlassesDebugHost.class, FuzziPeripherals.MODID + ":" + GLASSES_DEBUG_HOST_NAME);
        }
    }

    private static Item createGlassesItem() {
        if (com.mrfuzzihead.fuzziperipherals.content.glasses.BaublesGlassesCompat.isExpandedAvailable()) {
            try {
                return (Item) Class.forName("com.mrfuzzihead.fuzziperipherals.content.glasses.ItemBaublesGlasses")
                    .getConstructor()
                    .newInstance();
            } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
                // Fall back to the helmet-only item when the optional Baubles variant cannot be constructed.
            }
        }
        return new ItemGlasses();
    }

    public static void registerNeural() {
        if (neuralInterface == null) {
            neuralInterface = createNeuralInterfaceItem();
            GameRegistry.registerItem(neuralInterface, NEURAL_INTERFACE_NAME);
        }
        if (neuralControlChip == null) {
            neuralControlChip = new ItemNeuralModule(
                NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
                NEURAL_CONTROL_CHIP_NAME);
            GameRegistry.registerItem(neuralControlChip, NEURAL_CONTROL_CHIP_NAME);
        }
        if (peripheralBay == null) {
            peripheralBay = new ItemNeuralModule(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID, PERIPHERAL_BAY_NAME);
            GameRegistry.registerItem(peripheralBay, PERIPHERAL_BAY_NAME);
        }
        if (neuralLink == null) {
            neuralLink = new ItemNeuralModule(NeuralModuleItems.NEURAL_LINK_MODULE_ID, NEURAL_LINK_NAME);
            GameRegistry.registerItem(neuralLink, NEURAL_LINK_NAME);
        }
        if (Config.neuralDebugConnectorEnabled && neuralDebugConnector == null) {
            neuralDebugConnector = new com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralDebugConnector();
            GameRegistry.registerItem(neuralDebugConnector, NEURAL_DEBUG_CONNECTOR_NAME);
        }
    }

    private static Item createNeuralInterfaceItem() {
        if (BaublesNeuralCompat.isExpandedAvailable()) {
            try {
                return (Item) Class
                    .forName("com.mrfuzzihead.fuzziperipherals.content.neural.ItemBaublesNeuralInterface")
                    .getConstructor()
                    .newInstance();
            } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
                // Keep the base item registered inert when the optional Baubles variant cannot be constructed.
            }
        }
        return new ItemNeuralInterface();
    }

    public static void registerComputerUpgrade() {
        if (computerUpgrade != null) {
            return;
        }
        computerUpgrade = new ItemComputerUpgrade();
        GameRegistry.registerItem(computerUpgrade, "computer_upgrade");
    }

    public static void registerToolHost() {
        if (toolHost != null) {
            return;
        }
        toolHost = new ItemToolHost();
        GameRegistry.registerItem(toolHost, "tool_host");
    }

    public static void registerItemSelector() {
        if (itemSelector != null) {
            return;
        }
        itemSelector = new BlockItemSelector();
        GameRegistry.registerBlock(itemSelector, ItemBlockTooltip.class, ITEM_SELECTOR_NAME);
        GameRegistry.registerTileEntity(TileItemSelector.class, FuzziPeripherals.MODID + ":" + ITEM_SELECTOR_NAME);
    }

    public static void registerPlayerInterface() {
        if (playerInterface != null) {
            return;
        }
        permissionCard = new ItemPermissionCard();
        GameRegistry.registerItem(permissionCard, "permission_card");
        playerInterface = new BlockPlayerInterface();
        GameRegistry.registerBlock(playerInterface, ItemBlockTooltip.class, PLAYER_INTERFACE_NAME);
        GameRegistry
            .registerTileEntity(PlayerInterfaceTile.class, FuzziPeripherals.MODID + ":" + PLAYER_INTERFACE_NAME);
    }

    public static void registerPeripheralRack() {
        if (peripheralRack != null) {
            return;
        }
        peripheralRack = new BlockPeripheralRack();
        GameRegistry.registerBlock(peripheralRack, ItemBlockTooltip.class, PERIPHERAL_RACK_NAME);
        GameRegistry.registerTileEntity(TilePeripheralRack.class, FuzziPeripherals.MODID + ":" + PERIPHERAL_RACK_NAME);
    }

    public static void registerTeleporter() {
        if (teleporter != null) {
            return;
        }
        teleporter = new BlockTeleporter();
        GameRegistry.registerBlock(teleporter, ItemBlockTooltip.class, TELEPORTER_NAME);
        GameRegistry.registerTileEntity(TileTeleporter.class, FuzziPeripherals.MODID + ":" + TELEPORTER_NAME);
        teleporterLinker = new ItemTeleporterLinker();
        GameRegistry.registerItem(teleporterLinker, "teleporter_linker");
        teleporterUpgrade = new ItemTeleporterUpgrade();
        GameRegistry.registerItem(teleporterUpgrade, "teleporter_upgrade");
    }

    public static void registerEnvironmentSensor() {
        if (environmentSensor != null) {
            return;
        }
        environmentSensor = new BlockEnvironmentSensor();
        GameRegistry.registerBlock(environmentSensor, ItemBlockTooltip.class, ENVIRONMENT_SENSOR_NAME);
        GameRegistry
            .registerTileEntity(TileEnvironmentSensor.class, FuzziPeripherals.MODID + ":" + ENVIRONMENT_SENSOR_NAME);
    }

    public static void registerMEBridge() {
        if (meBridge != null) {
            return;
        }
        meBridge = new BlockMEBridge();
        GameRegistry.registerBlock(meBridge, ItemBlockTooltip.class, ME_BRIDGE_NAME);
        GameRegistry.registerTileEntity(TileMEBridge.class, FuzziPeripherals.MODID + ":" + ME_BRIDGE_NAME);
    }

    public static void registerSensor() {
        if (sensor != null) {
            return;
        }
        sensor = new BlockSensor();
        GameRegistry.registerBlock(sensor, ItemBlockTooltip.class, SENSOR_NAME);
        GameRegistry.registerTileEntity(TileSensor.class, FuzziPeripherals.MODID + ":" + SENSOR_NAME);
    }

    public static void registerDebugPeripheral() {
        if (debugPeripheral != null) {
            return;
        }
        debugPeripheral = new BlockDebugPeripheral();
        GameRegistry.registerBlock(debugPeripheral, ItemBlockTooltip.class, DEBUG_PERIPHERAL_NAME);
        GameRegistry
            .registerTileEntity(TileDebugPeripheral.class, FuzziPeripherals.MODID + ":" + DEBUG_PERIPHERAL_NAME);
    }

    /**
     * One creative tab for the whole mod. The icon is resolved lazily so it works before the debug block exists.
     */
    public static final CreativeTabs CREATIVE_TAB = new CreativeTabs(FuzziPeripherals.MODID) {

        @Override
        public Item getTabIconItem() {
            if (sensor != null) {
                return Item.getItemFromBlock(sensor);
            }
            return debugPeripheral == null ? Items.redstone : Item.getItemFromBlock(debugPeripheral);
        }
    };
}
