package com.mrfuzzihead.fuzziperipherals.content.binding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;

/**
 * Player hand access abstraction. Main-hand access works on every install; offhand access and offhand action priority
 * come from GTNH Backhand when present. Tests can install an {@link Access} to simulate an offhand without the mod.
 */
public final class HeldHands {

    private static final String BACKHAND_MOD_ID = "backhand";

    /** Hand backend used by the production resolver and unit-test doubles. */
    public interface Access {

        HeldHand activeHand(EntityPlayer player);

        ItemStack mainStack(EntityPlayer player);

        ItemStack offStack(EntityPlayer player);

        void registerOffhandPriority(Class<? extends Item> itemClass);

        default void setOffStack(EntityPlayer player, ItemStack stack) {}
    }

    private static final Access NO_BACKHAND = new Access() {

        @Override
        public HeldHand activeHand(EntityPlayer player) {
            return HeldHand.MAIN_HAND;
        }

        @Override
        public ItemStack mainStack(EntityPlayer player) {
            return player == null ? null : player.getCurrentEquippedItem();
        }

        @Override
        public ItemStack offStack(EntityPlayer player) {
            return null;
        }

        @Override
        public void registerOffhandPriority(Class<? extends Item> itemClass) {}
    };

    private static volatile Access access;
    private static volatile Boolean backhandLoaded;

    private HeldHands() {}

    public static boolean backhandAvailable() {
        return isBackhandLoaded();
    }

    public static HeldStack main(EntityPlayer player) {
        return new HeldStack(HeldHand.MAIN_HAND, currentAccess().mainStack(player));
    }

    public static HeldStack off(EntityPlayer player) {
        return new HeldStack(HeldHand.OFF_HAND, currentAccess().offStack(player));
    }

    public static HeldStack active(EntityPlayer player) {
        if (player == null) {
            return new HeldStack(HeldHand.MAIN_HAND, null);
        }
        Access current = currentAccess();
        return current.activeHand(player) == HeldHand.OFF_HAND ? off(player) : main(player);
    }

    public static HeldStack opposite(EntityPlayer player, HeldHand hand) {
        if (hand == HeldHand.OFF_HAND) {
            return main(player);
        }
        return off(player);
    }

    /** Locate the hand holding this exact stack reference, defaulting to the main hand for direct item callbacks. */
    public static HeldStack locate(EntityPlayer player, ItemStack source) {
        HeldStack off = off(player);
        if (source != null && off.getStack() == source) {
            return off;
        }
        return new HeldStack(HeldHand.MAIN_HAND, source);
    }

    public static HeldStack opposite(EntityPlayer player, ItemStack source) {
        return opposite(player, locate(player, source).getHand());
    }

    /** Active hand first, then the other hand; used for symmetric pairing resolution. */
    public static List<HeldStack> heldStacks(EntityPlayer player) {
        if (player == null) {
            return Collections.emptyList();
        }
        HeldStack active = active(player);
        HeldStack first = active.getHand() == HeldHand.OFF_HAND ? off(player) : main(player);
        HeldStack second = active.getHand() == HeldHand.OFF_HAND ? main(player) : off(player);
        List<HeldStack> result = new ArrayList<>(2);
        result.add(first);
        result.add(second);
        return result;
    }

    public static void registerOffhandPriority(Class<? extends Item> itemClass) {
        currentAccess().registerOffhandPriority(itemClass);
    }

    /** Clears or replaces the offhand stack when the optional Backhand backend is installed. */
    public static void setOffStack(EntityPlayer player, ItemStack stack) {
        currentAccess().setOffStack(player, stack);
    }

    /** Test-only seam for simulating Backhand's offhand without loading the mod/mixins. */
    public static void setAccessForTest(Access replacement) {
        access = replacement;
    }

    public static void resetForTest() {
        synchronized (HeldHands.class) {
            access = null;
        }
    }

    private static Access currentAccess() {
        Access current = access;
        if (current != null) {
            return current;
        }
        synchronized (HeldHands.class) {
            if (access == null) {
                access = createAccess();
            }
            return access;
        }
    }

    private static Access createAccess() {
        if (!isBackhandLoaded()) {
            return NO_BACKHAND;
        }
        return new BackhandAccess();
    }

    private static boolean isBackhandLoaded() {
        Boolean current = backhandLoaded;
        if (current != null) {
            return current;
        }
        synchronized (HeldHands.class) {
            if (backhandLoaded == null) {
                boolean loaded;
                try {
                    loaded = Loader.isModLoaded(BACKHAND_MOD_ID);
                } catch (RuntimeException | LinkageError ignored) {
                    loaded = false;
                }
                backhandLoaded = loaded;
            }
            return backhandLoaded;
        }
    }
}
