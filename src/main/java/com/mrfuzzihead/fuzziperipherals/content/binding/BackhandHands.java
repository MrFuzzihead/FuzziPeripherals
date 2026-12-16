package com.mrfuzzihead.fuzziperipherals.content.binding;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;

/**
 * Reflection-only optional bridge to GTNH Backhand. Keeping the mod id and API method calls reflective means the base
 * mod still loads and works without Backhand; only offhand access and offhand priority registration use it when the mod
 * is present.
 */
final class BackhandHands {

    private static final String MOD_ID = "backhand";
    private static final Set<Class<? extends Item>> PRIORITY_REGISTERED = new HashSet<>();

    private static volatile boolean resolved;
    private static volatile boolean available;
    private static Method getOffhandItem;
    private static Method isUsingOffhand;
    private static Method getMainhandItem;
    private static Method addOffhandPriorityItem;

    private BackhandHands() {}

    static boolean isAvailable() {
        resolve();
        return available;
    }

    static ItemStack offhand(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        resolve();
        if (!available) {
            return null;
        }
        try {
            Object value = getOffhandItem.invoke(null, player);
            return value instanceof ItemStack ? (ItemStack) value : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    static ItemStack mainhand(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        resolve();
        if (available) {
            try {
                if (Boolean.TRUE.equals(isUsingOffhand.invoke(null, player))) {
                    Object value = getMainhandItem.invoke(player);
                    return value instanceof ItemStack ? (ItemStack) value : null;
                }
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                // Fall back to vanilla current item below.
            }
        }
        return player.getCurrentEquippedItem();
    }

    static boolean isUsingOffhand(EntityPlayer player) {
        if (player == null) {
            return false;
        }
        resolve();
        if (!available) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(isUsingOffhand.invoke(null, player));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    static void registerOffhandPriority(Class<? extends Item> itemClass) {
        if (itemClass == null) {
            return;
        }
        resolve();
        if (!available) {
            return;
        }
        synchronized (PRIORITY_REGISTERED) {
            if (!PRIORITY_REGISTERED.add(itemClass)) {
                return;
            }
            try {
                addOffhandPriorityItem.invoke(null, (Object) new Class<?>[] { itemClass });
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                PRIORITY_REGISTERED.remove(itemClass);
            }
        }
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        synchronized (BackhandHands.class) {
            if (resolved) {
                return;
            }
            resolved = true;
            try {
                if (!Loader.isModLoaded(MOD_ID)) {
                    return;
                }
                Class<?> utils = Class.forName("xonin.backhand.api.core.BackhandUtils");
                Class<?> playerApi = Class.forName("xonin.backhand.api.core.IBackhandPlayer");
                getOffhandItem = utils.getMethod("getOffhandItem", EntityPlayer.class);
                isUsingOffhand = utils.getMethod("isUsingOffhand", EntityPlayer.class);
                addOffhandPriorityItem = utils.getMethod("addOffhandPriorityItem", Class[].class);
                getMainhandItem = playerApi.getMethod("getMainhandItem");
                available = true;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                available = false;
                getOffhandItem = null;
                isUsingOffhand = null;
                getMainhandItem = null;
                addOffhandPriorityItem = null;
            }
        }
    }
}
