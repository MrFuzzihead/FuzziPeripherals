package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.IEntityOwnable;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Persistent custom neural host slot stored on a non-player entity's Forge entity-data compound. The exact Neural
 * Interface stack and all of its module NBT travel with the entity and never occupy a head/armor equipment slot.
 */
public final class MobNeuralSlot {

    public static final String TAG_HOST = "fuzziperipherals_neural_host";
    public static final String TAG_STACK = "stack";

    private MobNeuralSlot() {}

    /** Any non-player entity is eligible; children are intentionally allowed. */
    public static boolean isEligible(Entity entity) {
        return entity != null && !(entity instanceof EntityPlayer);
    }

    public static boolean has(Entity entity) {
        return get(entity) != null;
    }

    /** Loads a defensive copy of the attached interface stack, or null when absent/malformed. */
    public static ItemStack get(Entity entity) {
        if (!isEligible(entity)) {
            return null;
        }
        NBTTagCompound data = entity.getEntityData();
        if (data == null || !data.hasKey(TAG_HOST, 10)) {
            return null;
        }
        NBTTagCompound host = data.getCompoundTag(TAG_HOST);
        if (!host.hasKey(TAG_STACK, 10)) {
            return null;
        }
        try {
            NBTTagCompound stackTag = (NBTTagCompound) host.getCompoundTag(TAG_STACK)
                .copy();
            ItemStack stack = ItemStack.loadItemStackFromNBT(stackTag);
            if (stack == null || !(stack.getItem() instanceof ItemNeuralInterface) || stack.stackSize != 1) {
                return null;
            }
            return stack;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Stores an exact copy of the interface stack without modifying equipment/armor slots. */
    public static boolean save(Entity entity, ItemStack stack) {
        if (!isEligible(entity) || stack == null
            || !(stack.getItem() instanceof ItemNeuralInterface)
            || stack.stackSize != 1) {
            return false;
        }
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        NBTTagCompound stackTag = new NBTTagCompound();
        copy.writeToNBT(stackTag);
        NBTTagCompound host = new NBTTagCompound();
        host.setTag(TAG_STACK, stackTag);
        NBTTagCompound data = entity.getEntityData();
        if (data == null) {
            return false;
        }
        data.setTag(TAG_HOST, host);
        return true;
    }

    public static void clear(Entity entity) {
        if (entity != null) {
            NBTTagCompound data = entity.getEntityData();
            if (data != null) {
                data.removeTag(TAG_HOST);
            }
        }
    }

    /** False when a tamed/owned entity belongs to a different player than the actor. */
    public static boolean isOwnerCompatible(Entity entity, EntityPlayer player) {
        return player != null && isOwnerCompatible(entity, player.getUniqueID());
    }

    /** UUID-based owner restriction check used by server lifecycle and neural control authorization. */
    public static boolean isOwnerCompatible(Entity entity, UUID playerUuid) {
        if (entity == null || playerUuid == null) {
            return false;
        }
        String playerId = playerUuid.toString();
        if (entity instanceof IEntityOwnable) {
            String ownerId = ((IEntityOwnable) entity).func_152113_b();
            if (ownerId != null && !ownerId.isEmpty() && !ownerId.equals(playerId)) {
                return false;
            }
        }
        if (entity instanceof EntityHorse) {
            EntityHorse horse = (EntityHorse) entity;
            if (horse.isTame()) {
                String ownerId = horse.func_152119_ch();
                if (ownerId != null && !ownerId.isEmpty() && !ownerId.equals(playerId)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean isControlledBy(Entity entity, EntityPlayer player) {
        if (entity == null || player == null || player.getUniqueID() == null) {
            return false;
        }
        ItemStack stack = get(entity);
        if (stack == null) {
            return false;
        }
        UUID owner = NeuralNbt.getOwner(stack);
        return owner != null && owner.equals(player.getUniqueID()) && isOwnerCompatible(entity, player.getUniqueID());
    }
}
