package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;

/**
 * Bounded hardware slot storage nested in a physical Peripheral Bay module item stack's own NBT. Each hardware entry
 * stores the exact inserted item stack and optional detached-safe tile NBT. Hardware stacks and tile NBT travel with
 * the bay item when the module is removed and reinserted.
 */
public final class PeripheralBayStorage {

    public static final String BAY_TAG = "fuzziperipherals_bay";
    public static final String SCHEMA_TAG = "schema";
    public static final String SLOTS_TAG = "slots";
    public static final String ITEM_TAG = "item";
    public static final String TILE_TAG = "tile";
    public static final int SCHEMA_VERSION = 1;

    private enum State {
        ABSENT,
        SUPPORTED,
        UNSUPPORTED
    }

    private PeripheralBayStorage() {}

    public static int maxSlots() {
        return Math.max(1, Math.min(6, Config.neuralRackSlots));
    }

    public static final class Entry {

        private final NBTTagCompound itemTag;
        private final NBTTagCompound tileTag;

        public Entry(ItemStack stack, NBTTagCompound tileTag) {
            this.itemTag = serializeStack(stack);
            this.tileTag = copyCompound(tileTag);
        }

        private Entry(NBTTagCompound itemTag, NBTTagCompound tileTag) {
            this.itemTag = copyCompound(itemTag);
            this.tileTag = copyCompound(tileTag);
        }

        public ItemStack getItemStack() {
            if (itemTag == null) {
                return null;
            }
            try {
                ItemStack loaded = ItemStack.loadItemStackFromNBT(copyCompound(itemTag));
                if (loaded != null) {
                    loaded.stackSize = 1;
                }
                return loaded;
            } catch (RuntimeException e) {
                return null;
            }
        }

        public NBTTagCompound getTileNbt() {
            return copyCompound(tileTag);
        }

        public Entry withItem(ItemStack stack, boolean keepTileWhenSame) {
            NBTTagCompound nextItem = serializeStack(stack);
            NBTTagCompound nextTile = keepTileWhenSame && sameStackTag(itemTag, nextItem) ? tileTag : null;
            return new Entry(nextItem, nextTile);
        }

        public Entry withTile(NBTTagCompound tileNbt) {
            return new Entry(itemTag, tileNbt);
        }

        NBTTagCompound itemTagInternal() {
            return itemTag;
        }

        NBTTagCompound toNbt() {
            NBTTagCompound tag = new NBTTagCompound();
            if (itemTag != null) {
                tag.setTag(ITEM_TAG, copyCompound(itemTag));
            }
            if (tileTag != null) {
                tag.setTag(TILE_TAG, copyCompound(tileTag));
            }
            return tag;
        }

        static Entry parse(NBTTagCompound tag) {
            if (tag == null || !tag.hasKey(ITEM_TAG, 10)) {
                return null;
            }
            NBTTagCompound item = copyCompound(tag.getCompoundTag(ITEM_TAG));
            if (loadValidStack(item) == null) {
                return null;
            }
            NBTTagCompound tile = null;
            if (tag.hasKey(TILE_TAG)) {
                if (!tag.hasKey(TILE_TAG, 10)) {
                    return null;
                }
                tile = copyCompound(tag.getCompoundTag(TILE_TAG));
            }
            return new Entry(item, tile);
        }
    }

    public static boolean isStructurallyValid(ItemStack bayStack) {
        State state = state(bayStack);
        if (state == State.ABSENT) {
            return true;
        }
        if (state == State.UNSUPPORTED) {
            return false;
        }
        NBTTagCompound bay = bayStack.getTagCompound()
            .getCompoundTag(BAY_TAG);
        if (!bay.hasKey(SLOTS_TAG)) {
            return true;
        }
        if (!bay.hasKey(SLOTS_TAG, 9)) {
            return false;
        }
        NBTTagList slots = bay.getTagList(SLOTS_TAG, 10);
        if (slots.tagCount() > maxSlots()) {
            return false;
        }
        for (int i = 0; i < slots.tagCount(); i++) {
            if (!slots.getCompoundTagAt(i)
                .hasKey(ITEM_TAG, 10)) {
                return false;
            }
            if (Entry.parse(slots.getCompoundTagAt(i)) == null) {
                return false;
            }
        }
        return true;
    }

    public static List<Entry> readEntries(ItemStack bayStack) {
        if (state(bayStack) != State.SUPPORTED) {
            return new ArrayList<>();
        }
        NBTTagCompound bay = bayStack.getTagCompound()
            .getCompoundTag(BAY_TAG);
        if (!bay.hasKey(SLOTS_TAG, 9)) {
            return new ArrayList<>();
        }
        NBTTagList slots = bay.getTagList(SLOTS_TAG, 10);
        int maxSlots = maxSlots();
        List<Entry> result = new ArrayList<>();
        for (int i = 0; i < slots.tagCount() && result.size() < maxSlots; i++) {
            Entry entry = Entry.parse(slots.getCompoundTagAt(i));
            if (entry != null) {
                result.add(entry);
            }
        }
        return result;
    }

    public static int size(ItemStack bayStack) {
        return readEntries(bayStack).size();
    }

    public static ItemStack getHardware(ItemStack bayStack, int slot) {
        List<Entry> entries = readEntries(bayStack);
        if (slot < 0 || slot >= entries.size()) {
            return null;
        }
        return entries.get(slot)
            .getItemStack();
    }

    public static NBTTagCompound getTileNbt(ItemStack bayStack, int slot) {
        List<Entry> entries = readEntries(bayStack);
        if (slot < 0 || slot >= entries.size()) {
            return null;
        }
        return entries.get(slot)
            .getTileNbt();
    }

    /** Whether the stack is an explicitly registered RackModules provider accepted hardware stack. */
    public static boolean isAcceptedHardware(ItemStack stack, World world) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        return RackModules.canCreate(stack, world, 0, 0, 0);
    }

    /**
     * Atomically updates one bounded hardware slot (null clears). Rejects invalid/foreign/unowned structures, oversized
     * slot counts, stack sizes other than one and unregistered or provider-excluded items without mutating NBT.
     */
    public static boolean setHardware(ItemStack bayStack, int slot, ItemStack hardware, World world) {
        if (bayStack == null || slot < 0 || slot >= maxSlots()) {
            return false;
        }
        State state = state(bayStack);
        if (state == State.UNSUPPORTED || !isStructurallyValid(bayStack)) {
            return false;
        }
        if (hardware != null) {
            if (hardware.stackSize != 1 || hardware.getItem() == null || !isAcceptedHardware(hardware, world)) {
                return false;
            }
        }
        List<Entry> entries = readEntries(bayStack);
        if (hardware == null) {
            if (slot >= entries.size()) {
                return true;
            }
            entries.remove(slot);
        } else if (slot < entries.size()) {
            entries.set(
                slot,
                entries.get(slot)
                    .withItem(hardware, true));
        } else {
            if (entries.size() >= maxSlots()) {
                return false;
            }
            entries.add(new Entry(hardware, null));
        }
        return write(bayStack, entries);
    }

    public static boolean removeHardware(ItemStack bayStack, int slot, World world) {
        return setHardware(bayStack, slot, null, world);
    }

    public static boolean addHardware(ItemStack bayStack, ItemStack hardware, World world) {
        int next = size(bayStack);
        return next < maxSlots() && setHardware(bayStack, next, hardware, world);
    }

    public static boolean updateTileNbt(ItemStack bayStack, int slot, NBTTagCompound tileNbt) {
        if (bayStack == null || slot < 0 || state(bayStack) != State.SUPPORTED || !isStructurallyValid(bayStack)) {
            return false;
        }
        List<Entry> entries = readEntries(bayStack);
        if (slot < 0 || slot >= entries.size()) {
            return false;
        }
        entries.set(
            slot,
            entries.get(slot)
                .withTile(tileNbt));
        return write(bayStack, entries);
    }

    public static boolean clear(ItemStack bayStack) {
        if (bayStack == null || state(bayStack) == State.UNSUPPORTED) {
            return false;
        }
        return write(bayStack, Collections.<Entry>emptyList());
    }

    public static boolean write(ItemStack bayStack, List<Entry> entries) {
        if (bayStack == null || entries == null) {
            return false;
        }
        State state = state(bayStack);
        if (state == State.UNSUPPORTED) {
            return false;
        }
        if (entries.size() > maxSlots()) {
            return false;
        }
        NBTTagList slots = new NBTTagList();
        for (Entry entry : entries) {
            if (entry == null || entry.getItemStack() == null) {
                return false;
            }
            slots.appendTag(entry.toNbt());
        }
        NBTTagCompound root = getOrCreateRoot(bayStack);
        if (root == null) {
            return false;
        }
        if (entries.isEmpty()) {
            root.removeTag(BAY_TAG);
            if (root.hasNoTags()) {
                bayStack.setTagCompound(null);
            }
            return true;
        }
        NBTTagCompound bay = new NBTTagCompound();
        bay.setInteger(SCHEMA_TAG, SCHEMA_VERSION);
        bay.setTag(SLOTS_TAG, slots);
        root.setTag(BAY_TAG, bay);
        return true;
    }

    private static State state(ItemStack bayStack) {
        if (bayStack == null || !bayStack.hasTagCompound()) {
            return State.ABSENT;
        }
        NBTTagCompound root = bayStack.getTagCompound();
        if (root == null || !root.hasKey(BAY_TAG)) {
            return State.ABSENT;
        }
        if (!root.hasKey(BAY_TAG, 10)) {
            return State.UNSUPPORTED;
        }
        NBTTagCompound bay = root.getCompoundTag(BAY_TAG);
        if (!bay.hasKey(SCHEMA_TAG, 3) || bay.getInteger(SCHEMA_TAG) != SCHEMA_VERSION) {
            return State.UNSUPPORTED;
        }
        return State.SUPPORTED;
    }

    private static NBTTagCompound getOrCreateRoot(ItemStack stack) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        return root;
    }

    private static ItemStack loadValidStack(NBTTagCompound tag) {
        try {
            ItemStack stack = ItemStack.loadItemStackFromNBT(copyCompound(tag));
            return stack == null || stack.getItem() == null ? null : stack;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static NBTTagCompound serializeStack(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        NBTTagCompound tag = new NBTTagCompound();
        copy.writeToNBT(tag);
        return tag;
    }

    private static boolean sameStackTag(NBTTagCompound first, NBTTagCompound second) {
        if (first == null || second == null) {
            return false;
        }
        ItemStack a = loadValidStack(first);
        ItemStack b = loadValidStack(second);
        if (a == null || b == null) {
            return false;
        }
        return a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage()
            && ItemStack.areItemStackTagsEqual(a, b);
    }

    private static NBTTagCompound copyCompound(NBTTagCompound tag) {
        return tag == null ? null : (NBTTagCompound) tag.copy();
    }
}
