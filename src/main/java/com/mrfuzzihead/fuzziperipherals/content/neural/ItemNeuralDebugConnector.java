package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/** Temporary debug-only connector that opens a mob host's neural terminal for its owner. */
public class ItemNeuralDebugConnector extends Item {

    public ItemNeuralDebugConnector() {
        setUnlocalizedName("fuzziperipherals.neural_debug_connector");
        setTextureName("fuzziperipherals:neural_interface");
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        if (player == null || target == null || player.worldObj == null || player.worldObj.isRemote) {
            return false;
        }
        return MobNeuralHostEvents.tryOpenConnector(player, target);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("item.fuzziperipherals.neural_debug_connector.tooltip"));
    }
}
