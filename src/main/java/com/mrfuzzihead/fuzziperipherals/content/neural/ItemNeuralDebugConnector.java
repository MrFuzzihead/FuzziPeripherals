package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/** Temporary debug-only connector that opens a mob host's neural terminal for its owner. */
public class ItemNeuralDebugConnector extends Item {

    public ItemNeuralDebugConnector() {
        setUnlocalizedName("fuzziperipherals.neural_debug_connector");
        setTextureName("fuzziperipherals:neural_interface");
        setMaxStackSize(1);
        if (Config.neuralDebugConnectorEnabled) {
            setCreativeTab(ContentRegistry.CREATIVE_TAB);
        }
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        if (player == null || target == null || player.worldObj == null) {
            return false;
        }
        if (!Config.neuralDebugConnectorEnabled) {
            if (!player.worldObj.isRemote) {
                player.addChatMessage(
                    new ChatComponentText(
                        "The Neural Debug Connector is disabled. Enable [neural] debugConnectorEnabled=true (debugging only) and restart."));
            }
            return false;
        }
        if (player.worldObj.isRemote) {
            // Tell Backhand's client interaction path that this hand handled the entity click so it does not send a
            // duplicate entity-use packet for the empty/offhand pass.
            return MobNeuralSlot.isEligible(target);
        }
        return MobNeuralHostEvents.tryOpenConnector(player, target);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("item.fuzziperipherals.neural_debug_connector.tooltip"));
    }
}
