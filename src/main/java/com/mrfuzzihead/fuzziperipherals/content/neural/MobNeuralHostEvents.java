package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHand;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldStack;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Server-side attach/eject/drop/access interactions and client attachment synchronization for mob hosts. */
public final class MobNeuralHostEvents {

    /**
     * Backhand can send a second entity-interaction packet for the same click when the local hand action returns
     * false (for example empty-hand sneak-eject or a client-side item callback). Remember the first handled
     * interaction briefly so the duplicate packet cannot undo an eject or re-open a terminal.
     */
    private static final long DUPLICATE_INTERACTION_TICKS = 4L;
    private static final Map<UUID, InteractionStamp> LAST_HANDLED_INTERACTION = new ConcurrentHashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onEntityInteract(EntityInteractEvent event) {
        if (event == null || event.isCanceled()
            || event.entityPlayer == null
            || event.target == null
            || event.entityPlayer.worldObj == null
            || event.entityPlayer.worldObj.isRemote) {
            return;
        }
        EntityPlayer player = event.entityPlayer;
        Entity target = event.target;
        if (!MobNeuralSlot.isEligible(target)) {
            return;
        }
        if (isDuplicateInteraction(player, target)) {
            FuzziPeripherals.LOG.info(
                "[mob-host] ignored duplicate entity interaction player={} target={} tick={}",
                player.getUniqueID(),
                target.getUniqueID(),
                player.worldObj.getTotalWorldTime());
            if (event.isCancelable()) {
                event.setCanceled(true);
            }
            return;
        }
        ItemStack neural = findHeld(player, ItemNeuralInterface.class);
        if (neural != null) {
            rememberHandledInteraction(player, target);
            tryAttach(player, target, neural);
            if (event.isCancelable()) {
                event.setCanceled(true);
            }
            return;
        }
        ItemStack connector = findHeld(player, ItemNeuralDebugConnector.class);
        if (connector != null) {
            rememberHandledInteraction(player, target);
            NeuralMobTerminalService.openTerminal(player, target);
            if (event.isCancelable()) {
                event.setCanceled(true);
            }
            return;
        }
        ItemStack active = HeldHands.active(player)
            .getStack();
        if (player.isSneaking() && (active == null || active.stackSize <= 0) && MobNeuralSlot.has(target)) {
            if (tryEject(player, target)) {
                rememberHandledInteraction(player, target);
                if (event.isCancelable()) {
                    event.setCanceled(true);
                }
            }
        }
    }

    static void resetInteractionDedupe() {
        LAST_HANDLED_INTERACTION.clear();
    }

    private static boolean isDuplicateInteraction(EntityPlayer player, Entity target) {
        if (player == null || target == null || player.getUniqueID() == null || player.worldObj == null) {
            return false;
        }
        InteractionStamp last = LAST_HANDLED_INTERACTION.get(player.getUniqueID());
        if (last == null || last.world != player.worldObj) {
            return false;
        }
        UUID targetUuid = target.getUniqueID();
        if (targetUuid == null || last.targetUuid == null || !last.targetUuid.equals(targetUuid)) {
            return false;
        }
        int dimension = player.worldObj.provider == null ? Integer.MIN_VALUE : player.worldObj.provider.dimensionId;
        if (last.dimension != dimension) {
            return false;
        }
        long delta = player.worldObj.getTotalWorldTime() - last.tick;
        return delta >= 0L && delta < DUPLICATE_INTERACTION_TICKS;
    }

    private static void rememberHandledInteraction(EntityPlayer player, Entity target) {
        if (player == null || target == null
            || player.getUniqueID() == null
            || player.worldObj == null
            || target.getUniqueID() == null) {
            return;
        }
        int dimension = player.worldObj.provider == null ? Integer.MIN_VALUE : player.worldObj.provider.dimensionId;
        LAST_HANDLED_INTERACTION.put(
            player.getUniqueID(),
            new InteractionStamp(
                target.getUniqueID(),
                player.worldObj,
                dimension,
                player.worldObj.getTotalWorldTime()));
    }

    public static boolean tryAttach(EntityPlayer player, Entity target, ItemStack stack) {
        if (player == null || target == null
            || stack == null
            || !MobNeuralSlot.isEligible(target)
            || !NeuralHostManager.isEnabled()) {
            return false;
        }
        if (!(stack.getItem() instanceof ItemNeuralInterface) || stack.stackSize != 1) {
            return false;
        }
        if (target.isDead || !isAlive(target)) {
            player.addChatMessage(new ChatComponentText("That entity cannot host a Neural Interface."));
            return false;
        }
        if (target.worldObj != player.worldObj) {
            return false;
        }
        if (!MobNeuralSlot.isOwnerCompatible(target, player)) {
            player.addChatMessage(new ChatComponentText("This entity belongs to another player."));
            return false;
        }
        if (MobNeuralSlot.has(target)) {
            player.addChatMessage(new ChatComponentText("This entity already has a Neural Interface."));
            return false;
        }
        boolean wasUnclaimed = NeuralNbt.getOwner(stack) == null;
        if (!NeuralHostManager.ensureOwnedBy(player, stack)) {
            player.addChatMessage(new ChatComponentText("This Neural Interface belongs to another player."));
            return false;
        }
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        if (!MobNeuralSlot.save(target, copy)) {
            return false;
        }
        if (!player.capabilities.isCreativeMode) {
            consumeOne(player, stack);
        }
        markPlayerDirty(player);
        player.addChatMessage(
            new ChatComponentText(
                (wasUnclaimed ? "Neural Interface claimed and attached to " : "Neural Interface attached to ")
                    + target.getCommandSenderName()
                    + "."));
        FuzziPeripherals.LOG.info("[mob-host] attached target={} owner={}", target.getUniqueID(), player.getUniqueID());
        broadcastAttachment(target, true);
        NeuralHostManager.refreshMobHost(target);
        return true;
    }

    public static boolean tryEject(EntityPlayer player, Entity target) {
        if (player == null || target == null || !MobNeuralSlot.has(target)) {
            return false;
        }
        if (!MobNeuralSlot.isOwnerCompatible(target, player) || !MobNeuralSlot.isControlledBy(target, player)) {
            player.addChatMessage(new ChatComponentText("You do not control this Neural Interface."));
            return false;
        }
        ItemStack removed = NeuralHostManager.detachMobHost(target);
        if (removed == null) {
            return false;
        }
        if (player.inventory != null) {
            if (!player.inventory.addItemStackToInventory(removed)) {
                player.dropPlayerItemWithRandomChoice(removed, false);
            }
        } else {
            player.dropPlayerItemWithRandomChoice(removed, false);
        }
        markPlayerDirty(player);
        player.addChatMessage(new ChatComponentText("Neural Interface removed from host."));
        FuzziPeripherals.LOG.info("[mob-host] ejected target={} owner={}", target.getUniqueID(), player.getUniqueID());
        broadcastAttachment(target, false);
        return true;
    }

    public static boolean tryOpenConnector(EntityPlayer player, Entity target) {
        return NeuralMobTerminalService.openTerminal(player, target);
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (event == null || event.entityLiving == null
            || event.entityLiving.worldObj == null
            || event.entityLiving.worldObj.isRemote) {
            return;
        }
        EntityLivingBase entity = event.entityLiving;
        if (!MobNeuralSlot.has(entity)) {
            return;
        }
        ItemStack stack = NeuralHostManager.detachMobHost(entity);
        if (stack != null) {
            event.drops.add(new EntityItem(entity.worldObj, entity.posX, entity.posY, entity.posZ, stack));
            broadcastAttachment(entity, false);
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event == null || !(event.entityPlayer instanceof EntityPlayerMP)
            || event.target == null
            || event.entityPlayer.worldObj == null
            || event.entityPlayer.worldObj.isRemote) {
            return;
        }
        if (!MobNeuralSlot.isEligible(event.target)) {
            return;
        }
        NeuralNetwork.sendAttachmentSync(
            (EntityPlayerMP) event.entityPlayer,
            event.target.getEntityId(),
            MobNeuralSlot.has(event.target));
    }

    public static void broadcastAttachment(Entity entity, boolean attached) {
        if (entity == null || !(entity.worldObj instanceof WorldServer)) {
            return;
        }
        WorldServer world = (WorldServer) entity.worldObj;
        Set<EntityPlayer> players = world.getEntityTracker()
            .getTrackingPlayers(entity);
        for (EntityPlayer player : players) {
            if (player instanceof EntityPlayerMP) {
                NeuralNetwork.sendAttachmentSync((EntityPlayerMP) player, entity.getEntityId(), attached);
            }
        }
    }

    private static ItemStack findHeld(EntityPlayer player, Class<?> itemType) {
        if (player == null || itemType == null) {
            return null;
        }
        for (HeldStack held : HeldHands.heldStacks(player)) {
            ItemStack stack = held.getStack();
            if (stack != null && stack.stackSize > 0 && itemType.isInstance(stack.getItem())) {
                return stack;
            }
        }
        return null;
    }

    private static void consumeOne(EntityPlayer player, ItemStack stack) {
        if (player == null || stack == null) {
            return;
        }
        stack.stackSize--;
        if (stack.stackSize > 0) {
            return;
        }
        HeldHand hand = HeldHands.locate(player, stack)
            .getHand();
        if (hand == HeldHand.MAIN_HAND && player.inventory != null) {
            ItemStack current = player.inventory.getCurrentItem();
            ItemStack[] main = player.inventory.mainInventory;
            int currentSlot = player.inventory.currentItem;
            boolean holdsThisStack = current == stack
                || (main != null && currentSlot >= 0 && currentSlot < main.length && main[currentSlot] == stack);
            if (holdsThisStack) {
                player.inventory.setInventorySlotContents(currentSlot, null);
            }
        } else {
            stack.stackSize = 0;
            if (hand == HeldHand.OFF_HAND) {
                HeldHands.setOffStack(player, null);
            }
        }
    }

    private static boolean isAlive(Entity entity) {
        return !(entity instanceof EntityLivingBase) || ((EntityLivingBase) entity).isEntityAlive();
    }

    private static final class InteractionStamp {

        private final UUID targetUuid;
        private final net.minecraft.world.World world;
        private final int dimension;
        private final long tick;

        private InteractionStamp(UUID targetUuid, net.minecraft.world.World world, int dimension, long tick) {
            this.targetUuid = targetUuid;
            this.world = world;
            this.dimension = dimension;
            this.tick = tick;
        }
    }

    private static void markPlayerDirty(EntityPlayer player) {
        if (player == null || player.inventory == null) {
            return;
        }
        player.inventory.markDirty();
        if (player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            if (mp.inventoryContainer != null) {
                mp.inventoryContainer.detectAndSendChanges();
            }
        }
    }
}
