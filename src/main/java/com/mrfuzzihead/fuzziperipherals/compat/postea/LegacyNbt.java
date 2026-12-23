package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

/** Pure legacy tile-entity NBT conversions. Every failure returns a diagnostic and never mutates the input tree. */
final class LegacyNbt {

    enum RackModuleKind {
        SENSOR,
        ENVIRONMENT_SENSOR,
        PLAYER_INTERFACE,
        DEBUG_PERIPHERAL
    }

    static final class RackModuleEntry {

        final RackModuleKind kind;
        final ItemStack displayStack;
        final String legacyChildTypeKey;

        RackModuleEntry(RackModuleKind kind, ItemStack displayStack, String legacyChildTypeKey) {
            this.kind = kind;
            this.displayStack = displayStack == null ? null : displayStack.copy();
            this.legacyChildTypeKey = legacyChildTypeKey;
        }
    }

    static final class Result {

        final NBTTagCompound tag;
        final String error;

        private Result(NBTTagCompound tag, String error) {
            this.tag = tag;
            this.error = error;
        }

        static Result ok(NBTTagCompound tag) {
            return new Result(tag, null);
        }

        static Result fail(String error) {
            return new Result(null, error);
        }

        boolean succeeded() {
            return error == null;
        }
    }

    private LegacyNbt() {}

    /** Builds a clean target TE tag with the old coordinates, matching Postea's positional convention. */
    static NBTTagCompound cleanTileTag(String targetId, NBTTagCompound oldTag) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", targetId);
        if (oldTag != null && oldTag.hasKey("x", Constants.NBT.TAG_ANY_NUMERIC)
            && oldTag.hasKey("y", Constants.NBT.TAG_ANY_NUMERIC)
            && oldTag.hasKey("z", Constants.NBT.TAG_ANY_NUMERIC)) {
            tag.setInteger("x", oldTag.getInteger("x"));
            tag.setInteger("y", oldTag.getInteger("y"));
            tag.setInteger("z", oldTag.getInteger("z"));
        }
        return tag;
    }

    static Result convertBareTile(NBTTagCompound oldTag, String targetTileId) {
        return Result.ok(cleanTileTag(targetTileId, oldTag));
    }

    static Result convertSelector(NBTTagCompound oldTag, LegacyStacks.ItemResolver resolver, String targetTileId) {
        NBTTagCompound tag = cleanTileTag(targetTileId, oldTag);
        for (int i = 0; i < 9; i++) {
            String key = "Stack" + i;
            if (!oldTag.hasKey(key)) {
                continue;
            }
            if (!oldTag.hasKey(key, Constants.NBT.TAG_COMPOUND)) {
                return Result.fail(key + " is not a compound");
            }
            LegacyStacks.Result converted = LegacyStacks.convert(oldTag.getCompoundTag(key), resolver, true);
            if (!converted.succeeded()) {
                return Result.fail(key + ": " + converted.error);
            }
            if (!converted.empty) {
                tag.setTag(key, converted.stack);
            }
        }
        return Result.ok(tag);
    }

    static Result convertTicketMachine(NBTTagCompound oldTag, LegacyStacks.ItemResolver resolver, String targetTileId) {
        if (oldTag.hasKey("Items") && !oldTag.hasKey("Items", Constants.NBT.TAG_LIST)) {
            return Result.fail("Items is not a list");
        }
        NBTTagCompound tag = cleanTileTag(targetTileId, oldTag);
        if (oldTag.hasKey("owner", Constants.NBT.TAG_STRING)) {
            tag.setString("owner", oldTag.getString("owner"));
        }
        NBTTagList oldItems = oldTag.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        NBTTagList newItems = new NBTTagList();
        for (int i = 0; i < oldItems.tagCount(); i++) {
            NBTTagCompound oldEntry = oldItems.getCompoundTagAt(i);
            if (oldEntry.hasNoTags()) {
                continue;
            }
            int slot = oldEntry.getByte("Slot") & 0xff;
            if (slot < 0 || slot >= 3) {
                return Result.fail("Items[" + i + "] has invalid slot " + slot);
            }
            LegacyStacks.Result converted = LegacyStacks.convert(oldEntry, resolver, false);
            if (!converted.succeeded()) {
                return Result.fail("Items[" + i + "]: " + converted.error);
            }
            if (converted.empty) {
                continue;
            }
            converted.stack.setByte("Slot", (byte) slot);
            newItems.appendTag(converted.stack);
        }
        tag.setTag("Items", newItems);
        return Result.ok(tag);
    }

    static int ticketMachineMetadata(NBTTagCompound oldTag) {
        if (oldTag == null) {
            return 0;
        }
        boolean has = oldTag.hasKey("hasTicket") && oldTag.getBoolean("hasTicket");
        NBTTagList items = oldTag.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound entry = items.getCompoundTagAt(i);
            if ((entry.getByte("Slot") & 0xff) == 2 && entry.getInteger("Count") > 0) {
                has = true;
            }
        }
        return has ? 1 : 0;
    }

    static Result convertPlayerInterface(NBTTagCompound oldTag, LegacyStacks.ItemResolver resolver,
        String targetTileId) {
        Result state = convertPlayerInterfaceState(oldTag, resolver);
        if (!state.succeeded()) {
            return state;
        }
        NBTTagCompound tag = cleanTileTag(targetTileId, oldTag);
        copyInto(state.tag, tag);
        return Result.ok(tag);
    }

    /** Converts only the portable player-interface state (card slots/sides), without coordinates or TE id. */
    static Result convertPlayerInterfaceState(NBTTagCompound oldTag, LegacyStacks.ItemResolver resolver) {
        NBTTagCompound state = new NBTTagCompound();
        if (oldTag == null) {
            return Result.ok(state);
        }
        if (oldTag.hasKey("items") && !oldTag.hasKey("items", Constants.NBT.TAG_LIST)) {
            return Result.fail("items is not a list");
        }
        NBTTagList oldItems = oldTag.getTagList("items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < oldItems.tagCount(); i++) {
            NBTTagCompound oldEntry = oldItems.getCompoundTagAt(i);
            if (oldEntry.hasNoTags()) {
                continue;
            }
            if (i >= 8) {
                return Result.fail("items[" + i + "] exceeds 8 card slots");
            }
            LegacyStacks.Result converted = LegacyStacks.convert(oldEntry, resolver, false);
            if (!converted.succeeded()) {
                return Result.fail("items[" + i + "]: " + converted.error);
            }
            if (!converted.empty) {
                state.setTag("card" + i, converted.stack);
            }
        }
        if (oldTag.hasKey("inputSide", Constants.NBT.TAG_STRING)) {
            state.setString("inputSide", oldTag.getString("inputSide"));
        }
        if (oldTag.hasKey("outputSide", Constants.NBT.TAG_STRING)) {
            state.setString("outputSide", oldTag.getString("outputSide"));
        }
        return Result.ok(state);
    }

    static Result convertTeleporter(NBTTagCompound oldTag, boolean tierTwo, String targetTileId) {
        if (oldTag.hasKey("links") && !oldTag.hasKey("links", Constants.NBT.TAG_LIST)) {
            return Result.fail("links is not a list");
        }
        NBTTagList oldLinks = oldTag.getTagList("links", Constants.NBT.TAG_COMPOUND);
        if (oldLinks.tagCount() > 8) {
            return Result.fail("links has " + oldLinks.tagCount() + " entries; target supports at most 8");
        }
        String legacyName = oldTag.hasKey("tTag", Constants.NBT.TAG_STRING) ? oldTag.getString("tTag")
            .trim() : "";
        NBTTagList newLinks = new NBTTagList();
        for (int i = 0; i < oldLinks.tagCount(); i++) {
            NBTTagCompound oldLink = oldLinks.getCompoundTagAt(i);
            if (!oldLink.hasKey("linkX", Constants.NBT.TAG_ANY_NUMERIC)
                || !oldLink.hasKey("linkY", Constants.NBT.TAG_ANY_NUMERIC)
                || !oldLink.hasKey("linkZ", Constants.NBT.TAG_ANY_NUMERIC)
                || !oldLink.hasKey("linkDim", Constants.NBT.TAG_ANY_NUMERIC)) {
                return Result.fail("links[" + i + "] is missing linkX/linkY/linkZ/linkDim");
            }
            NBTTagCompound newLink = new NBTTagCompound();
            newLink.setInteger("x", oldLink.getInteger("linkX"));
            newLink.setInteger("y", oldLink.getInteger("linkY"));
            newLink.setInteger("z", oldLink.getInteger("linkZ"));
            newLink.setInteger("dim", oldLink.getInteger("linkDim"));
            if (!legacyName.isEmpty()) {
                newLink.setString("name", legacyName);
            }
            newLinks.appendTag(newLink);
        }
        int maxLinks = tierTwo ? 8 : 1;
        if (!tierTwo && oldLinks.tagCount() > maxLinks) {
            // Preserve extra legacy links rather than dropping them; target clamps to 1..8 on load.
            maxLinks = oldLinks.tagCount();
        }
        NBTTagCompound tag = cleanTileTag(targetTileId, oldTag);
        tag.setInteger("maxLinks", maxLinks);
        tag.setTag("links", newLinks);
        return Result.ok(tag);
    }

    static Result convertMEBridge(NBTTagCompound oldTag, String targetTileId) {
        NBTTagCompound tag = cleanTileTag(targetTileId, oldTag);
        if (oldTag.hasKey("node", Constants.NBT.TAG_COMPOUND)) {
            tag.setTag(
                "node",
                oldTag.getCompoundTag("node")
                    .copy());
        }
        return Result.ok(tag);
    }

    static Result convertPeripheralRack(NBTTagCompound oldTag, Map<Integer, RackModuleEntry> modulesByBlockId,
        LegacyStacks.ItemResolver itemResolver, int maxSlots, String targetTileId) {
        if (oldTag.hasKey("ids") && !oldTag.hasKey("ids", Constants.NBT.TAG_INT_ARRAY)) {
            return Result.fail("ids is not an int array");
        }
        int[] ids = oldTag.getIntArray("ids");
        if (ids.length > maxSlots) {
            return Result.fail("container has " + ids.length + " modules; target rack has " + maxSlots + " slots");
        }
        NBTTagList modules = new NBTTagList();
        for (int oldId : ids) {
            RackModuleEntry entry = modulesByBlockId.get(oldId);
            if (entry == null) {
                return Result.fail("unsupported contained block id " + oldId);
            }
            if (entry.displayStack == null || entry.displayStack.getItem() == null) {
                return Result.fail("missing target display item for contained block id " + oldId);
            }
            NBTTagCompound module = new NBTTagCompound();
            ItemStack display = entry.displayStack.copy();
            display.stackSize = 1;
            module.setTag("item", display.writeToNBT(new NBTTagCompound()));
            if (entry.kind == RackModuleKind.PLAYER_INTERFACE) {
                NBTTagCompound child = entry.legacyChildTypeKey != null
                    && oldTag.hasKey(entry.legacyChildTypeKey, Constants.NBT.TAG_COMPOUND)
                        ? oldTag.getCompoundTag(entry.legacyChildTypeKey)
                        : new NBTTagCompound();
                Result state = convertPlayerInterfaceState(child, itemResolver);
                if (!state.succeeded()) {
                    return Result.fail("contained player interface: " + state.error);
                }
                if (!state.tag.hasNoTags()) {
                    module.setTag("tile", state.tag);
                }
            }
            modules.appendTag(module);
        }
        NBTTagCompound tag = cleanTileTag(targetTileId, oldTag);
        tag.setTag("modules", modules);
        return Result.ok(tag);
    }

    /** Rewrites an old Peripherals++ repeater carrying pending teleporter link state into target linker NBT. */
    static boolean convertRepeaterLinkerPayload(NBTTagCompound stackRoot) {
        if (stackRoot == null || !stackRoot.hasKey("tag", Constants.NBT.TAG_COMPOUND)) {
            return false;
        }
        NBTTagCompound tag = stackRoot.getCompoundTag("tag");
        if (!tag.hasKey("p++LinkX", Constants.NBT.TAG_ANY_NUMERIC)
            || !tag.hasKey("p++LinkY", Constants.NBT.TAG_ANY_NUMERIC)
            || !tag.hasKey("p++LinkZ", Constants.NBT.TAG_ANY_NUMERIC)
            || !tag.hasKey("p++LinkDim", Constants.NBT.TAG_ANY_NUMERIC)) {
            return false;
        }
        tag.setInteger("sourceDim", tag.getInteger("p++LinkDim"));
        tag.setInteger("sourceX", tag.getInteger("p++LinkX"));
        tag.setInteger("sourceY", tag.getInteger("p++LinkY"));
        tag.setInteger("sourceZ", tag.getInteger("p++LinkZ"));
        tag.removeTag("p++LinkDim");
        tag.removeTag("p++LinkX");
        tag.removeTag("p++LinkY");
        tag.removeTag("p++LinkZ");
        if (tag.hasKey("display", Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound display = tag.getCompoundTag("display");
            display.removeTag("Lore");
            if (display.hasNoTags()) {
                tag.removeTag("display");
            }
        }
        return true;
    }

    /** Adds the tier-two capacity snapshot to an old teleporter T2 block item. */
    static boolean convertTierTwoTeleporterItemPayload(NBTTagCompound stackRoot, String targetTileId) {
        if (stackRoot == null) {
            return false;
        }
        NBTTagCompound root = stackRoot.hasKey("tag", Constants.NBT.TAG_COMPOUND) ? stackRoot.getCompoundTag("tag")
            : new NBTTagCompound();
        NBTTagCompound tile = root.hasKey("tile", Constants.NBT.TAG_COMPOUND) ? root.getCompoundTag("tile")
            : new NBTTagCompound();
        tile.setString("id", targetTileId);
        tile.setInteger("maxLinks", 8);
        root.setTag("tile", tile);
        stackRoot.setTag("tag", root);
        return true;
    }

    /** Converts an old peripheral-container item stack (old TE NBT stored at the item tag root) to a rack snapshot. */
    static Result convertPeripheralContainerItemPayload(NBTTagCompound stackRoot,
        Map<Integer, RackModuleEntry> modulesByBlockId, LegacyStacks.ItemResolver itemResolver, int maxSlots,
        String targetTileId) {
        if (stackRoot == null) {
            return Result.fail("missing item stack NBT");
        }
        NBTTagCompound oldRoot = stackRoot.hasKey("tag", Constants.NBT.TAG_COMPOUND) ? stackRoot.getCompoundTag("tag")
            : new NBTTagCompound();
        Result tile = convertPeripheralRack(oldRoot, modulesByBlockId, itemResolver, maxSlots, targetTileId);
        if (!tile.succeeded()) {
            return tile;
        }
        NBTTagCompound newRoot = new NBTTagCompound();
        newRoot.setTag("tile", tile.tag);
        stackRoot.setTag("tag", newRoot);
        return Result.ok(newRoot);
    }

    private static void copyInto(NBTTagCompound source, NBTTagCompound target) {
        for (Object keyObject : source.func_150296_c()) {
            String key = (String) keyObject;
            target.setTag(
                key,
                source.getTag(key)
                    .copy());
        }
    }
}
