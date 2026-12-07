package com.mrfuzzihead.fuzziperipherals.client.nei;

import net.minecraft.item.ItemStack;

import codechicken.nei.api.API;

public final class NeiIntegration {

    private NeiIntegration() {}

    public static void register() {
        TurtleUpgradeRecipeHandler handler = new TurtleUpgradeRecipeHandler();
        // ComputerCraft only adds turtle upgrades with IDs below 64 to its creative/NEI list.
        // Add our high-ID left-upgraded variants explicitly so the upgraded turtles are searchable too.
        for (ItemStack stack : handler.getItemListEntries()) {
            API.addItemListEntry(stack);
        }
        API.registerRecipeHandler(handler);
        API.registerUsageHandler(handler);
    }
}
