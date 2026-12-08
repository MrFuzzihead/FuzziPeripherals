package com.mrfuzzihead.fuzziperipherals.client.nei;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.client.nei.doc.DocumentationHandler;

import codechicken.nei.api.API;

public final class NeiIntegration {

    private NeiIntegration() {}

    public static void register() {
        TurtleUpgradeRecipeHandler handler = new TurtleUpgradeRecipeHandler();
        // ComputerCraft only adds turtle upgrades with IDs below 64 to its creative/NEI list.
        // Add our high-ID left-upgraded variants as additional variants. Do not use addItemListEntry here: it
        // replaces the item's normal getSubItems list, which would hide ComputerCraft's Mining/Felling/Digging/
        // Farming/Melee turtles because they share the expanded turtle item.
        for (ItemStack stack : handler.getItemListEntries()) {
            API.addItemVariant(stack.getItem(), stack);
        }
        API.registerRecipeHandler(handler);
        API.registerUsageHandler(handler);
        API.registerRecipeHandler(new DocumentationHandler());
        API.registerUsageHandler(new DocumentationHandler());
    }
}
