package com.mrfuzzihead.fuzziperipherals.compat.postea;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

/**
 * Converts legacy serialized item stacks (including OpenPeripheral/OpenMods string {@code id} stacks) into clean
 * numeric-id ItemStack NBT. No Postea or live registry types are referenced here.
 */
final class LegacyStacks {

    interface ItemResolver {

        /** Resolve a legacy registry name (for example {@code minecraft:stone}) to a live item template. */
        ItemStack resolveNamed(String name, int damage);

        /** Resolve a retired numeric item id to a live item template. */
        ItemStack resolveLegacyId(int oldId, int damage);
    }

    static final class Result {

        final NBTTagCompound stack;
        final boolean empty;
        final String error;

        private Result(NBTTagCompound stack, boolean empty, String error) {
            this.stack = stack;
            this.empty = empty;
            this.error = error;
        }

        static Result empty() {
            return new Result(null, true, null);
        }

        static Result ok(NBTTagCompound stack) {
            return new Result(stack, false, null);
        }

        static Result fail(String error) {
            return new Result(null, false, error);
        }

        boolean succeeded() {
            return error == null;
        }
    }

    private LegacyStacks() {}

    static Result convert(NBTTagCompound old, ItemResolver resolver, boolean normalizeCount) {
        if (old == null || old.hasNoTags()) {
            return Result.empty();
        }
        boolean named = old.hasKey("id", Constants.NBT.TAG_STRING);
        boolean numeric = old.hasKey("idExt", Constants.NBT.TAG_INT) || old.hasKey("id", Constants.NBT.TAG_ANY_NUMERIC);
        if (!named && !numeric) {
            // Empty compounds are common in legacy inventory lists; an unknown-tag payload is malformed.
            return Result.empty();
        }
        int count = old.hasKey("Count", Constants.NBT.TAG_ANY_NUMERIC) ? old.getInteger("Count") : 0;
        if (count <= 0) {
            return Result.empty();
        }
        int damage = old.hasKey("Damage", Constants.NBT.TAG_ANY_NUMERIC) ? old.getShort("Damage") : 0;
        ItemStack template;
        if (named) {
            String name = old.getString("id");
            if (name == null || name.isEmpty()) {
                return Result.fail("empty item id");
            }
            template = resolver.resolveNamed(name, damage);
        } else {
            int id = numericId(old);
            template = resolver.resolveLegacyId(id, damage);
        }
        if (template == null || template.getItem() == null) {
            String idDescription = named ? old.getString("id") : Integer.toString(numericId(old));
            return Result.fail("unresolved item id " + idDescription);
        }
        int targetDamage = template.getItemDamage();
        if (targetDamage < 0) {
            targetDamage = damage;
        }
        ItemStack converted = new ItemStack(template.getItem(), normalizeCount ? 1 : count, targetDamage);
        if (old.hasKey("tag", Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound stackTag = (NBTTagCompound) old.getCompoundTag("tag")
                .copy();
            if (!stackTag.hasNoTags()) {
                converted.setTagCompound(stackTag);
            }
        }
        NBTTagCompound result = new NBTTagCompound();
        converted.writeToNBT(result);
        return Result.ok(result);
    }

    static int numericId(NBTTagCompound old) {
        if (old.hasKey("idExt", Constants.NBT.TAG_INT)) {
            return old.getInteger("idExt");
        }
        if (old.hasKey("id", Constants.NBT.TAG_INT)) {
            return old.getInteger("id");
        }
        if (old.hasKey("id", Constants.NBT.TAG_SHORT)) {
            return old.getShort("id");
        }
        return old.hasKey("id", Constants.NBT.TAG_ANY_NUMERIC) ? old.getInteger("id") : 0;
    }
}
