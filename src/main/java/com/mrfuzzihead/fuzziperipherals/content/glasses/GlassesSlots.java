package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

/** Resolves the active glasses slot and terminal identity. */
public final class GlassesSlots {

    private static volatile GlassesSlot active = HelmetGlassesSlot.INSTANCE;

    private GlassesSlots() {}

    public static GlassesSlot active() {
        return active;
    }

    public static void setActive(GlassesSlot slot) {
        active = slot == null ? HelmetGlassesSlot.INSTANCE : slot;
    }

    public static ItemStack worn(EntityPlayer player) {
        ItemStack stack = active.get(player);
        return stack != null && stack.getItem() instanceof ItemGlasses ? stack : null;
    }

    public static long terminalId(EntityPlayer player) {
        ItemStack stack = worn(player);
        return stack == null ? 0L : TerminalId.get(stack);
    }

    public static boolean isWearing(EntityPlayer player) {
        return worn(player) != null;
    }
}
