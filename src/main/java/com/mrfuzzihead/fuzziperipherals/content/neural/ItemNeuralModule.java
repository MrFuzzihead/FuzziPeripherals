package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/**
 * Physical neural module item. The item carries an explicit stable module ID and registry item name so the
 * item-to-module mapping is validated in both directions and cannot drift from the registration name.
 */
public class ItemNeuralModule extends Item {

    private final String moduleId;
    private final String registryItemName;

    public ItemNeuralModule(String moduleId, String registryItemName) {
        if (!NeuralModuleItems.isKnownMapping(moduleId, registryItemName)) {
            throw new IllegalArgumentException(
                "Unsupported physical neural module mapping: " + moduleId + " / " + registryItemName);
        }
        this.moduleId = moduleId;
        this.registryItemName = registryItemName;
        setUnlocalizedName("fuzziperipherals." + registryItemName);
        setTextureName("fuzziperipherals:" + registryItemName);
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    public String getModuleId() {
        return moduleId;
    }

    public String getRegistryItemName() {
        return registryItemName;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("item.fuzziperipherals." + registryItemName + ".tooltip"));
    }
}
