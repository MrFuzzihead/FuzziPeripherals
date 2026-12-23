package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

/**
 * Pure ComputerCraft upgrade-id NBT rewrites. Handles placed turtle tile entities, turtle item stacks, pocket
 * computer item stacks, and the old Peripherals++ pocket container list. Unknown ids are kept verbatim.
 */
final class LegacyUpgradeNbt {

    static final String POCKET_UPGRADES_KEY = "fuzziperipherals:pocket_upgrades";
    static final String LEGACY_POCKET_UPGRADES_KEY = "upgrades";

    private static final Set<String> TURTLE_ITEM_NAMES = new HashSet<>();
    private static final Set<String> POCKET_ITEM_NAMES = new HashSet<>();

    static {
        for (String name : new String[] { "computercraft:cc-turtle", "cc-turtle", "computercraft:cc-turtleexpanded",
            "cc-turtleexpanded", "computercraft:cc-turtleadvanced", "cc-turtleadvanced" }) {
            TURTLE_ITEM_NAMES.add(name.toLowerCase(Locale.ROOT));
        }
        for (String name : new String[] { "computercraft:pocketcomputer", "pocketcomputer" }) {
            POCKET_ITEM_NAMES.add(name.toLowerCase(Locale.ROOT));
        }
    }

    private LegacyUpgradeNbt() {}

    static boolean rewriteStack(NBTTagCompound stack, Map<Integer, Integer> turtleMap, Map<Integer, Integer> pocketMap,
        Set<Integer> turtleItemIds, Set<Integer> pocketItemIds) {
        if (stack == null || stack.hasNoTags() || !stack.hasKey("tag", Constants.NBT.TAG_COMPOUND)) {
            return false;
        }
        boolean turtle = isTurtleItemStack(stack, turtleItemIds);
        boolean pocket = isPocketItemStack(stack, pocketItemIds);
        if (!turtle && !pocket) {
            return false;
        }
        NBTTagCompound itemTag = stack.getCompoundTag("tag");
        boolean changed = false;
        if (turtle) {
            changed |= rewriteTurtleTag(itemTag, turtleMap);
        }
        if (pocket) {
            changed |= rewritePocketTag(itemTag, pocketMap);
        }
        return changed;
    }

    static boolean rewriteTileEntity(NBTTagCompound tileEntity, Map<Integer, Integer> turtleMap) {
        if (tileEntity == null || turtleMap == null
            || turtleMap.isEmpty()
            || !tileEntity.hasKey("id", Constants.NBT.TAG_STRING)) {
            return false;
        }
        String id = tileEntity.getString("id");
        if ("turtle".equals(id) || "turtleex".equals(id) || "turtleadv".equals(id)) {
            return rewriteTurtleTag(tileEntity, turtleMap);
        }
        return false;
    }

    static boolean isTurtleItemStack(NBTTagCompound stack, Set<Integer> turtleItemIds) {
        if (stack.hasKey("id", Constants.NBT.TAG_STRING)) {
            return TURTLE_ITEM_NAMES.contains(
                stack.getString("id")
                    .toLowerCase(Locale.ROOT));
        }
        return turtleItemIds != null && turtleItemIds.contains(LegacyStacks.numericId(stack));
    }

    static boolean isPocketItemStack(NBTTagCompound stack, Set<Integer> pocketItemIds) {
        if (stack.hasKey("id", Constants.NBT.TAG_STRING)) {
            return POCKET_ITEM_NAMES.contains(
                stack.getString("id")
                    .toLowerCase(Locale.ROOT));
        }
        return pocketItemIds != null && pocketItemIds.contains(LegacyStacks.numericId(stack));
    }

    private static boolean rewriteTurtleTag(NBTTagCompound tag, Map<Integer, Integer> turtleMap) {
        if (tag == null || turtleMap == null || turtleMap.isEmpty()) {
            return false;
        }
        boolean changed = false;
        changed |= rewriteUpgradeKey(tag, "leftUpgrade", turtleMap);
        changed |= rewriteUpgradeKey(tag, "rightUpgrade", turtleMap);
        return changed;
    }

    private static boolean rewritePocketTag(NBTTagCompound tag, Map<Integer, Integer> pocketMap) {
        if (tag == null || pocketMap == null || pocketMap.isEmpty()) {
            return false;
        }
        boolean changed = false;
        if (tag.hasKey("upgrade", Constants.NBT.TAG_ANY_NUMERIC)) {
            int oldUpgrade = tag.getInteger("upgrade");
            Integer mapped = pocketMap.get(oldUpgrade);
            if (mapped != null && mapped != oldUpgrade) {
                tag.setInteger("upgrade", mapped);
                changed = true;
            }
        }
        Integer containerTarget = pocketMap.get(8);
        if (containerTarget != null && containerTarget == 20
            && tag.hasKey(LEGACY_POCKET_UPGRADES_KEY, Constants.NBT.TAG_LIST)) {
            NBTTagList oldList = tag.getTagList(LEGACY_POCKET_UPGRADES_KEY, Constants.NBT.TAG_FLOAT);
            NBTTagList converted = tag.hasKey(POCKET_UPGRADES_KEY, Constants.NBT.TAG_LIST)
                ? (NBTTagList) tag.getTagList(POCKET_UPGRADES_KEY, Constants.NBT.TAG_FLOAT)
                    .copy()
                : new NBTTagList();
            Set<Integer> seen = new HashSet<>();
            for (int i = 0; i < converted.tagCount(); i++) {
                seen.add((int) converted.func_150308_e(i));
            }
            for (int i = 0; i < oldList.tagCount(); i++) {
                int oldId = (int) oldList.func_150308_e(i);
                Integer mapped = pocketMap.get(oldId);
                int newId = mapped == null ? oldId : mapped;
                if (seen.add(newId)) {
                    converted.appendTag(new NBTTagFloat(newId));
                }
            }
            tag.setTag(POCKET_UPGRADES_KEY, converted);
            tag.removeTag(LEGACY_POCKET_UPGRADES_KEY);
            changed = true;
        }
        return changed;
    }

    private static boolean rewriteUpgradeKey(NBTTagCompound tag, String key, Map<Integer, Integer> mapping) {
        if (!tag.hasKey(key, Constants.NBT.TAG_ANY_NUMERIC)) {
            return false;
        }
        int oldId = tag.getInteger(key);
        if (oldId <= 0) {
            return false;
        }
        Integer mapped = mapping.get(oldId);
        if (mapped == null || mapped == oldId) {
            return false;
        }
        if (tag.hasKey(key, Constants.NBT.TAG_SHORT)) {
            tag.setShort(key, mapped.shortValue());
        } else {
            tag.setInteger(key, mapped);
        }
        return true;
    }
}
