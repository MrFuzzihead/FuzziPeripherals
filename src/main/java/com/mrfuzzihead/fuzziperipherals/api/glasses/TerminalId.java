package com.mrfuzzihead.fuzziperipherals.api.glasses;

import java.util.Locale;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** OPA-shaped terminal identity stored as a positive base-36 long in item NBT. */
public final class TerminalId {

    public static final String ROOT_TAG = "openp";
    public static final String GUID_TAG = "guid";
    private static final String BASE36 = "0123456789abcdefghijklmnopqrstuvwxyz";
    private static final Random RANDOM = new Random();

    private TerminalId() {}

    public static long get(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return 0L;
        }
        NBTTagCompound root = stack.getTagCompound();
        if (!root.hasKey(ROOT_TAG)) {
            return 0L;
        }
        NBTTagCompound openp = root.getCompoundTag(ROOT_TAG);
        if (openp.hasKey(GUID_TAG)) {
            long value = openp.getLong(GUID_TAG);
            if (value > 0L) {
                return value;
            }
        }
        if (openp.hasKey(GUID_TAG)) {
            String legacy = openp.getString(GUID_TAG);
            if (!legacy.isEmpty()) {
                try {
                    long value = Long.parseLong(legacy.toLowerCase(Locale.ROOT), 36);
                    return value > 0L ? value : 0L;
                } catch (NumberFormatException ignored) {
                    return 0L;
                }
            }
        }
        return 0L;
    }

    public static void set(ItemStack stack, long terminalId) {
        if (stack == null || terminalId <= 0L) {
            return;
        }
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        NBTTagCompound openp = root.hasKey(ROOT_TAG) ? root.getCompoundTag(ROOT_TAG) : new NBTTagCompound();
        openp.setLong(GUID_TAG, terminalId);
        root.setTag(ROOT_TAG, openp);
    }

    public static void clear(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return;
        }
        NBTTagCompound root = stack.getTagCompound();
        root.removeTag(ROOT_TAG);
        if (root.hasNoTags()) {
            stack.setTagCompound(null);
        }
    }

    public static long random() {
        for (int attempt = 0; attempt < 32; attempt++) {
            StringBuilder builder = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                builder.append(BASE36.charAt(RANDOM.nextInt(BASE36.length())));
            }
            long value = Long.parseLong(builder.toString(), 36);
            if (value > 0L) {
                return value;
            }
        }
        return 1L;
    }

    public static String format(long terminalId) {
        return Long.toString(terminalId, 36)
            .toUpperCase(Locale.ROOT);
    }
}
