package com.mrfuzzihead.fuzziperipherals.bootstrap.modules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

class ItemSelectorModuleTest {

    @Test
    void canLoadHonorsCoreAdapterAndSelectorGates() {
        boolean oldCore = Config.coreEnabled;
        boolean oldAdapters = Config.adaptersEnabled;
        boolean oldSelector = Config.itemSelectorEnabled;
        try {
            ItemSelectorModule module = new ItemSelectorModule();
            assertEquals("item_selector", module.getId());
            Config.coreEnabled = true;
            Config.adaptersEnabled = true;
            Config.itemSelectorEnabled = true;
            assertTrue(module.canLoad());

            Config.itemSelectorEnabled = false;
            assertFalse(module.canLoad());
            Config.itemSelectorEnabled = true;

            Config.adaptersEnabled = false;
            assertFalse(module.canLoad());
            Config.adaptersEnabled = true;

            Config.coreEnabled = false;
            assertFalse(module.canLoad());
        } finally {
            Config.coreEnabled = oldCore;
            Config.adaptersEnabled = oldAdapters;
            Config.itemSelectorEnabled = oldSelector;
        }
    }
}
