package com.mrfuzzihead.fuzziperipherals.content;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.debug.BlockDebugPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.debug.TileDebugPeripheral;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Block and tile registration. Registry names are stable from the first release.
 */
public final class ContentRegistry {

    public static final String DEBUG_PERIPHERAL_NAME = "debug_peripheral";

    public static Block debugPeripheral;

    private ContentRegistry() {}

    public static void registerDebugPeripheral() {
        if (debugPeripheral != null) {
            return;
        }
        debugPeripheral = new BlockDebugPeripheral();
        GameRegistry.registerBlock(debugPeripheral, DEBUG_PERIPHERAL_NAME);
        GameRegistry
            .registerTileEntity(TileDebugPeripheral.class, FuzziPeripherals.MODID + ":" + DEBUG_PERIPHERAL_NAME);
    }

    /**
     * One creative tab for the whole mod. The icon is resolved lazily so it works before the debug block exists.
     */
    public static final CreativeTabs CREATIVE_TAB = new CreativeTabs(FuzziPeripherals.MODID) {

        @Override
        public Item getTabIconItem() {
            return debugPeripheral == null ? Items.redstone : Item.getItemFromBlock(debugPeripheral);
        }
    };
}
