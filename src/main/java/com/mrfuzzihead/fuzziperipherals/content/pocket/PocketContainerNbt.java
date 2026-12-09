package com.mrfuzzihead.fuzziperipherals.content.pocket;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;

/** Namespaced NBT helpers for the pocket peripheral container. */
final class PocketContainerNbt {

    static final String UPGRADES = "fuzziperipherals:pocket_upgrades";

    private PocketContainerNbt() {}

    static List<Integer> get(ItemStack stack) {
        List<Integer> result = new ArrayList<>();
        NBTTagCompound tag = stack == null ? null : stack.getTagCompound();
        if (tag == null) {
            return result;
        }
        NBTTagList list = tag.getTagList(UPGRADES, 5);
        for (int i = 0; i < list.tagCount(); i++) {
            int id = (int) list.func_150308_e(i);
            if (!result.contains(id)) {
                result.add(id);
            }
        }
        return result;
    }

    static void add(ItemStack stack, int id) {
        if (stack == null) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        NBTTagList list = tag.getTagList(UPGRADES, 5);
        for (int i = 0; i < list.tagCount(); i++) {
            if ((int) list.func_150308_e(i) == id) {
                return;
            }
        }
        list.appendTag(new NBTTagFloat(id));
        tag.setTag(UPGRADES, list);
    }
}
