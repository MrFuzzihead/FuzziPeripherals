package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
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
        GlassesSlot current = active;
        if (current == HelmetGlassesSlot.INSTANCE && BaublesGlassesCompat.isAvailable()) {
            ItemStack bauble = BaublesGlassesCompat.getGlasses(player);
            if (bauble != null) {
                return bauble;
            }
            if (Config.glassesBaublesOnly) {
                return null;
            }
        }
        ItemStack stack = current.get(player);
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
