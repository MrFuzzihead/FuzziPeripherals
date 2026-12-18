package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlots;

/**
 * Shared server-side link path for binding glasses to a neural interface's persistent computer id.
 *
 * <p>
 * Binding never allocates a computer id or claims ownership: the neural item must already be owned/claimed and
 * carry a positive persistent id, and duplicate identities are refused before any glasses NBT mutates. The glasses
 * terminal identity ({@code openp.guid}) is preserved by {@link GlassesBindingService}. Client-side prediction lives
 * in the item {@code canBindHeld} methods; only the server commits NBT and sends feedback.
 * </p>
 */
public final class NeuralGlassesBinding {

    private NeuralGlassesBinding() {}

    /**
     * Try to bind one glasses stack to one neural interface stack. Returns true when the interaction is consumed
     * (success or explicit rejection with feedback), or false when the arguments are not a server-side glasses/neural
     * pairing at all.
     */
    public static boolean tryBind(EntityPlayer player, World world, ItemStack glassesStack, ItemStack neuralStack) {
        if (world == null || world.isRemote || player == null) {
            return false;
        }
        if (glassesStack == null || !(glassesStack.getItem() instanceof ItemGlasses)) {
            return false;
        }
        if (neuralStack == null || !(neuralStack.getItem() instanceof ItemNeuralInterface)) {
            return false;
        }

        int computerId = validateNeuralTarget(player, neuralStack);
        if (computerId <= 0) {
            return true;
        }
        int previous = ComputerBinding.getComputerId(glassesStack);
        if (previous == computerId && TerminalId.get(glassesStack) > 0L) {
            player.addChatMessage(
                new ChatComponentText("These glasses are already bound to Neural Interface " + computerId));
            return true;
        }
        GlassesBindingService.BindResult result = GlassesBindingService.bindStack(glassesStack, computerId);
        if (result == null) {
            return false;
        }
        long terminalId = result.terminalId;
        player.addChatMessage(
            new ChatComponentText(
                "Glasses bound to Neural Interface " + computerId
                    + " (terminal "
                    + TerminalId.format(terminalId)
                    + ")"));
        NeuralHostManager.auditLink(
            "glasses-bind",
            player.getUniqueID(),
            "computer=" + computerId + " terminal=" + TerminalId.format(terminalId));
        notifyHosts(computerId, previous);
        return true;
    }

    private static int validateNeuralTarget(EntityPlayer player, ItemStack neuralStack) {
        if (!NeuralHostManager.isEnabled()) {
            reject(player, "The neural interface module is disabled.");
            return -1;
        }
        if (!NeuralSlots.hasAvailableSlot()) {
            reject(player, "The Neural Interface requires a Baubles brain or head slot.");
            return -1;
        }
        UUID actorId = player.getUniqueID();
        if (actorId == null) {
            reject(player, "Unable to verify your player identity.");
            return -1;
        }
        UUID owner = NeuralNbt.getOwner(neuralStack);
        if (owner == null) {
            reject(player, "Wear the Neural Interface once to claim and activate it before binding glasses.");
            return -1;
        }
        if (!owner.equals(actorId)) {
            reject(player, "You do not own that Neural Interface.");
            return -1;
        }
        UUID hostId = NeuralNbt.getHostId(neuralStack);
        int computerId = NeuralNbt.getComputerId(neuralStack);
        if (hostId == null || computerId <= 0) {
            reject(player, "Wear the Neural Interface once to claim and activate it before binding glasses.");
            return -1;
        }
        if (NeuralHostManager.isIdentityDuplicated(player, neuralStack)) {
            NeuralHostManager.auditDenied(actorId, "bind-denied", "duplicate-stack");
            reject(
                player,
                "Neural Interface " + computerId + " is duplicated; remove the copies before binding glasses.");
            return -1;
        }
        if (NeuralHostManager.hasConflictingActiveHost(player, hostId, computerId)) {
            NeuralHostManager.auditDenied(actorId, "bind-denied", "computer-id-conflict");
            reject(
                player,
                "Neural Interface " + computerId + " is active on another host; remove the conflict before binding.");
            return -1;
        }
        return computerId;
    }

    private static void reject(EntityPlayer player, String message) {
        player.addChatMessage(new ChatComponentText(message));
    }

    private static void notifyHosts(int computerId, int previousComputerId) {
        refreshHost(computerId);
        if (previousComputerId > 0 && previousComputerId != computerId) {
            refreshHost(previousComputerId);
        }
    }

    private static void refreshHost(int computerId) {
        ComputerGlassesHost host = ComputerGlassesHosts.get(computerId);
        if (host instanceof NeuralComputerGlassesHost) {
            host.refresh();
        }
    }
}
