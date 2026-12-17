package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ClientComputer;

/**
 * The Brain bauble / item-hosted neural interface. N1 provides the item identity, slot/tooltip shell and NBT
 * contract; N2 adds the live ServerComputer host lifecycle behind the same item interface.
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
            String ownerName = resolveOwnerName(stack, player, owner);
            tooltip.add(EnumChatFormatting.GREEN + "Bound to " + (ownerName == null ? owner : ownerName));
        }
        int computerId = NeuralNbt.getComputerId(stack);
        if (computerId > 0) {
            tooltip.add(EnumChatFormatting.AQUA + "Computer: " + resolveComputerName(stack, computerId));
        }
    }

    private static String resolveOwnerName(ItemStack stack, EntityPlayer player, UUID owner) {
        String cached = NeuralNbt.getOwnerName(stack);
        if (cached != null) {
            return cached;
        }
        if (player != null) {
            if (owner.equals(player.getUniqueID())) {
                String ownName = playerName(player);
                if (ownName != null) {
                    return ownName;
                }
            }
            if (player.worldObj != null) {
                try {
                    EntityPlayer online = player.worldObj.func_152378_a(owner);
                    String onlineName = playerName(online);
                    if (onlineName != null) {
                        return onlineName;
                    }
                } catch (RuntimeException ignored) {
                    // Fall back to the persisted UUID when the client world has no player lookup.
                }
            }
        }
        return null;
    }

    private static String resolveComputerName(ItemStack stack, int computerId) {
        String label = NeuralNbt.getLabel(stack);
        if (label != null) {
            return label;
        }
        try {
            if (ComputerCraft.clientComputerRegistry != null) {
                ClientComputer computer = ComputerCraft.clientComputerRegistry.lookup(computerId);
                if (computer != null) {
                    String clientLabel = computer.getLabel();
                    if (clientLabel != null && !clientLabel.trim()
                        .isEmpty()) {
                        return clientLabel.trim();
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Fall back to the stable numeric computer id.
        }
        return Integer.toString(computerId);
    }

    private static String playerName(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        try {
            String name = player.getCommandSenderName();
            if (name != null && !name.trim()
                .isEmpty()) {
                return name.trim();
            }
        } catch (RuntimeException ignored) {
            // Fall through to a null name.
        }
        return null;
    }
}
