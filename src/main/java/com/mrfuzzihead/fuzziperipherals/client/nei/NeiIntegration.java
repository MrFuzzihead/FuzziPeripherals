package com.mrfuzzihead.fuzziperipherals.client.nei;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.mrfuzzihead.fuzziperipherals.client.nei.doc.DocumentationHandler;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketContainerUpgrade;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionUpgrade;

import codechicken.nei.api.API;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.pocket.items.PocketComputerItemFactory;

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
        addPocketUpgradeVariants();
    }

    private static void addPocketUpgradeVariants() {
        if (com.mrfuzzihead.fuzziperipherals.Config.pocketContainerEnabled) {
            addPocketUpgradeVariant(PocketContainerUpgrade.UPGRADE_ID);
        }
        if (com.mrfuzzihead.fuzziperipherals.Config.pocketMotionDetectorEnabled) {
            addPocketUpgradeVariant(PocketMotionUpgrade.UPGRADE_ID);
        }
    }

    private static void addPocketUpgradeVariant(int upgradeId) {
        for (ComputerFamily family : new ComputerFamily[] { ComputerFamily.Normal, ComputerFamily.Advanced }) {
            ItemStack stack = PocketComputerItemFactory.create(-1, null, family, false);
            if (stack == null) {
                continue;
            }
            NBTTagCompound tag = stack.getTagCompound();
            if (tag == null) {
                tag = new NBTTagCompound();
                stack.setTagCompound(tag);
            }
            tag.setInteger("upgrade", upgradeId);
            API.addItemVariant(stack.getItem(), stack);
        }
    }
}
