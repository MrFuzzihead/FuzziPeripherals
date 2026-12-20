package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.binding.BindableItem;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldStack;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.NeuralGlassesBinding;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ClientComputer;

/**
 * The Brain bauble / item-hosted neural interface. N1 provides the item identity, slot/tooltip shell and NBT
 * contract; N2 adds the live ServerComputer host lifecycle behind the same item interface.
 */
public class ItemNeuralInterface extends Item implements BindableItem {

    public ItemNeuralInterface() {
        setUnlocalizedName("fuzziperipherals.neural_interface");
        setTextureName("fuzziperipherals:neural_interface");
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (stack == null || world == null || player == null) {
            return stack;
        }
        if (world.isRemote) {
            if (HeldBindings.shouldConsumeClientPair(player, stack)) {
                // Returning a distinct stack makes the client consume the click so Backhand does not also trigger
                // the item in the other hand; the server commits the binding and sends the updated glasses NBT.
                return stack.copy();
            }
            return stack;
        }
        if (player.isSneaking()) {
            boolean pairingApplicable = HeldBindings.shouldConsumeClientPair(player, stack);
            if (HeldBindings.tryPair(stack, player, world) || pairingApplicable) {
                return stack;
            }
        }
        NeuralModuleBayService.tryOpen(player, stack);
        return stack;
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (stack == null || world == null || player == null) {
            return false;
        }
        // Let the client send its normal block-use packet so the server opens the GUI and keeps the container
        // authority server-side.
        if (world.isRemote) {
            return false;
        }
        if (player.isSneaking() && HeldBindings.tryPair(stack, player, world)) {
            return true;
        }
        return NeuralModuleBayService.tryOpen(player, stack);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (stack == null || world == null || player == null) {
            return false;
        }
        if (world.isRemote) {
            return player.isSneaking() && HeldBindings.shouldConsumeClientBlock(player, stack, world, x, y, z);
        }
        if (player.isSneaking() && HeldBindings.tryPair(stack, player, world)) {
            return true;
        }
        return NeuralModuleBayService.tryOpen(player, stack);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        if (player == null || target == null || player.worldObj == null) {
            return false;
        }
        if (player.worldObj.isRemote) {
            // Suppress Backhand's duplicate entity-use packet on the client; the server event handler performs the
            // authoritative attach/claim and sends the one chat confirmation.
            return MobNeuralSlot.isEligible(target);
        }
        return MobNeuralHostEvents.tryAttach(player, target, stack);
    }

    @Override
    public boolean canBindBlock(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean bindBlock(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean canBindHeld(ItemStack stack, EntityPlayer player, HeldStack target) {
        return stack != null && target != null
            && target.getStack() != null
            && target.getStack()
                .getItem() instanceof ItemGlasses;
    }

    @Override
    public boolean bindHeld(ItemStack stack, EntityPlayer player, World world, HeldStack target) {
        if (stack == null || player == null || target == null || target.getStack() == null) {
            return false;
        }
        ItemStack glassesStack = target.getStack();
        if (!(glassesStack.getItem() instanceof ItemGlasses)) {
            return false;
        }
        return NeuralGlassesBinding.tryBind(player, world, glassesStack, stack);
    }

    @Override
    public ItemStack wornStack(EntityPlayer player) {
        ItemStack worn = NeuralSlots.worn(player);
        return worn != null && worn.getItem() instanceof ItemNeuralInterface ? worn : null;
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
            tooltip.add(EnumChatFormatting.YELLOW + "Unclaimed - wear or right-click to claim");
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
