package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.lang.reflect.Field;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import dan200.computercraft.api.lua.LuaException;

/**
 * Applies the committed vanilla state changes for the neural control module's mob capability actions. Callers are
 * responsible
 * for validating the module and host authorization, config gates, action budget, recording, and auditing; this helper
 * only validates that the host supports the requested capability and updates its state. Unsupported hosts fail with a
 * clear {@link LuaException}.
 */
final class NeuralControlCapabilityHandlers {

    private static final String[] PIG_ZOMBIE_ANGER_FIELDS = { "angerLevel", "field_70837_d" };
    private static final String[] LIVING_PERSISTENCE_FIELDS = { "persistenceRequired", "field_82179_bU" };

    private NeuralControlCapabilityHandlers() {}

    static boolean sit(EntityLivingBase host, boolean sitting) throws LuaException {
        if (!(host instanceof EntityTameable) || !((EntityTameable) host).isTamed()) {
            throw new LuaException("Neural Control sit requires a tamed EntityTameable host");
        }
        ((EntityTameable) host).setSitting(sitting);
        return true;
    }

    static boolean love(EntityLivingBase host, EntityPlayer owner) throws LuaException {
        if (!(host instanceof EntityAnimal)) {
            throw new LuaException("Neural Control love requires an EntityAnimal host");
        }
        ((EntityAnimal) host).func_146082_f(owner);
        return true;
    }

    static boolean endLove(EntityLivingBase host) throws LuaException {
        if (!(host instanceof EntityAnimal)) {
            throw new LuaException("Neural Control endLove requires an EntityAnimal host");
        }
        ((EntityAnimal) host).resetInLove();
        return true;
    }

    static boolean setBaby(EntityLivingBase host, boolean baby) throws LuaException {
        if (!(host instanceof EntityAgeable)) {
            throw new LuaException("Neural Control setBaby requires an EntityAgeable host");
        }
        ((EntityAgeable) host).setGrowingAge(baby ? -24000 : 0);
        return true;
    }

    static boolean grow(EntityLivingBase host) throws LuaException {
        if (!(host instanceof EntityAgeable)) {
            throw new LuaException("Neural Control grow requires an EntityAgeable host");
        }
        ((EntityAgeable) host).setGrowingAge(0);
        return true;
    }

    static boolean shear(EntityLivingBase host) throws LuaException {
        if (!(host instanceof EntitySheep)) {
            throw new LuaException("Neural Control shear requires an EntitySheep host");
        }
        EntitySheep sheep = (EntitySheep) host;
        if (sheep.isChild() || sheep.getSheared()) {
            return false;
        }
        sheep.setSheared(true);
        World world = sheep.worldObj;
        if (world != null && !world.isRemote && Blocks.wool != null) {
            try {
                Item woolItem = Item.getItemFromBlock(Blocks.wool);
                if (woolItem != null) {
                    sheep.entityDropItem(new ItemStack(woolItem, 1, sheep.getFleeceColor()), 0.0F);
                }
            } catch (RuntimeException ignored) {
                // The wool drop is best-effort; the sheared state change still applies.
            }
        }
        return true;
    }

    static boolean setAngry(EntityLivingBase host, boolean angry) throws LuaException {
        if (host instanceof EntityWolf) {
            ((EntityWolf) host).setAngry(angry);
            return true;
        }
        if (host instanceof EntityPigZombie) {
            if (!setField(host, Integer.valueOf(angry ? 400 : 0), PIG_ZOMBIE_ANGER_FIELDS)) {
                throw new LuaException("Neural Control setAngry could not update the zombie pigman");
            }
            if (!angry) {
                try {
                    ((EntityLiving) host).setAttackTarget(null);
                    if (host instanceof EntityCreature) {
                        ((EntityCreature) host).setTarget(null);
                    }
                } catch (RuntimeException ignored) {
                    // Clearing the target is best-effort; the anger level has already been updated.
                }
            }
            return true;
        }
        throw new LuaException("Neural Control setAngry requires an EntityWolf or EntityPigZombie host");
    }

    static boolean setPowered(EntityLivingBase host, boolean powered) throws LuaException {
        if (!(host instanceof EntityCreeper)) {
            throw new LuaException("Neural Control setPowered requires an EntityCreeper host");
        }
        ((EntityCreeper) host).getDataWatcher()
            .updateObject(17, Byte.valueOf((byte) (powered ? 1 : 0)));
        return true;
    }

    static boolean setPersistent(EntityLivingBase host, boolean persistent) throws LuaException {
        if (host instanceof EntityPlayer) {
            // Players never despawn, so a persistence request is already satisfied.
            return true;
        }
        if (!(host instanceof EntityLiving)) {
            throw new LuaException("Neural Control setPersistent requires an EntityLiving host");
        }
        EntityLiving living = (EntityLiving) host;
        if (setField(living, Boolean.valueOf(persistent), LIVING_PERSISTENCE_FIELDS)) {
            return true;
        }
        if (persistent) {
            try {
                living.func_110163_bv();
                return true;
            } catch (RuntimeException ignored) {
                // Fall through to the failure below.
            }
        }
        throw new LuaException("Neural Control setPersistent could not update the host");
    }

    private static boolean setField(Object target, Object value, String... names) {
        if (target == null) {
            return false;
        }
        for (Class<?> type = target.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (String name : names) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    field.set(target, value);
                    return true;
                } catch (NoSuchFieldException ignored) {
                    // Try the next development or production field name.
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return false;
                }
            }
        }
        return false;
    }
}
