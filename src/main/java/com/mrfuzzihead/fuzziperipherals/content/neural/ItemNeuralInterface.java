package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/**
 * The Brain bauble / item-hosted neural interface. N1 provides the item identity, slot/tooltip shell and NBT
 * contract; the live ServerComputer host, terminal GUI and glasses binding land in later milestones.
 */
public class ItemNeuralInterface extends Item {

    public ItemNeuralInterface() {
        setUnlocalizedName("fuzziperipherals.neural_interface");
        setTextureName("fuzziperipherals:neural_interface");
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("item.fuzziperipherals.neural_interface.tooltip"));
        if (!NeuralSlots.hasAvailableSlot()) {
            tooltip.add(EnumChatFormatting.RED + "Requires a Baubles brain or head slot");
            return;
        }
        UUID owner = NeuralNbt.getOwner(stack);
        if (owner == null) {
            tooltip.add(EnumChatFormatting.YELLOW + "Unclaimed - wear to bind");
        } else {
            tooltip.add(EnumChatFormatting.GREEN + "Bound to " + owner);
        }
        int computerId = NeuralNbt.getComputerId(stack);
        if (computerId > 0) {
            tooltip.add(EnumChatFormatting.AQUA + "Computer: " + computerId);
        }
    }
}
