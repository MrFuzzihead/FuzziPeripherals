package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.mrfuzzihead.fuzziperipherals.Config;

/**
 * Bounded storage for neural modules under the neural item NBT root {@code fuzziperipherals_neural.modules}.
 *
 * <p>
 * Schema v1 is a compound with {@code schema: 1} and a {@code slots} list of compound entries. Each entry has a
 * required stable {@code id}, an optional installation item {@code stack} compound and optional bounded {@code data}
 * compound. Unknown/unsupported schemas are inert: reads see no modules and writers refuse to overwrite them.
 * Malformed, duplicate or oversized entries are skipped on read and rejected atomically on write without mutating
 * existing valid entries.
 * </p>
 *
 * <p>
 * Internal K0 seam for game tests and the neural module runtime; not a stable addon API. Item NBT is the only source
 * of truth. Callers that modify a live host's item stack should let {@link NeuralHostManager#scan} reconcile.
 * </p>
 */
public final class NeuralModuleStorage {

    public static final int SCHEMA_VERSION = 1;

    public static final String SCHEMA_TAG = "schema";
    public static final String SLOTS_TAG = "slots";

    private enum ContainerState {
        ABSENT,
        SUPPORTED,
        UNSUPPORTED
    }

    private NeuralModuleStorage() {}

    /** Deterministic uncompressed NBT byte size of module data, or 0 for null. */
    public static int serializedSize(NBTTagCompound data) {
        if (data == null) {
            return 0;
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            CompressedStreamTools.write(data, out);
            out.flush();
            return bytes.size();
        } catch (IOException e) {
            return Integer.MAX_VALUE;
        }
    }

    public static boolean isSupportedSchema(ItemStack stack) {
        return containerState(stack) == ContainerState.SUPPORTED;
    }

    public static boolean isUnsupportedSchema(ItemStack stack) {
        return containerState(stack) == ContainerState.UNSUPPORTED;
    }

    /** Reads valid entries in stored slot order; unknown schemas and malformed/duplicate entries are ignored. */
    public static List<NeuralModuleEntry> readEntries(ItemStack stack) {
        List<NeuralModuleEntry> result = new ArrayList<>();
        if (stack == null || containerState(stack) != ContainerState.SUPPORTED) {
            return result;
        }
        NBTTagCompound root = NeuralNbt.getRoot(stack);
        if (root == null) {
            return result;
        }
        NBTTagCompound modules = root.getCompoundTag(NeuralNbt.MODULES_TAG);
        if (!modules.hasKey(SLOTS_TAG, 9)) {
            return result;
        }
        NBTTagList slots = modules.getTagList(SLOTS_TAG, 10);
        int maxModules = Math.max(0, Config.neuralMaxModules);
        int maxDataBytes = Math.max(0, Config.neuralMaxModuleDataBytes);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < slots.tagCount() && result.size() < maxModules; i++) {
            NBTTagCompound slotTag = slots.getCompoundTagAt(i);
            NeuralModuleEntry entry = NeuralModuleEntry.parse(slotTag, maxDataBytes);
            if (entry == null || !seen.add(entry.getId())) {
                continue;
            }
            result.add(entry);
        }
        return result;
    }

    public static List<NeuralModuleEntry> getEntries(ItemStack stack) {
        return readEntries(stack);
    }

    public static List<String> listModules(ItemStack stack) {
        List<NeuralModuleEntry> entries = readEntries(stack);
        List<String> ids = new ArrayList<>(entries.size());
        for (NeuralModuleEntry entry : entries) {
            ids.add(entry.getId());
        }
        return ids;
    }

    public static List<String> listModuleIds(ItemStack stack) {
        return listModules(stack);
    }

    public static NeuralModuleEntry find(ItemStack stack, String moduleId) {
        if (!NeuralModuleId.isValid(moduleId)) {
            return null;
        }
        for (NeuralModuleEntry entry : readEntries(stack)) {
            if (moduleId.equals(entry.getId())) {
                return entry;
            }
        }
        return null;
    }

    public static NeuralModuleEntry getEntry(ItemStack stack, String moduleId) {
        return find(stack, moduleId);
    }

    public static boolean hasModule(ItemStack stack, String moduleId) {
        return find(stack, moduleId) != null;
    }

    public static NBTTagCompound getData(ItemStack stack, String moduleId) {
        NeuralModuleEntry entry = find(stack, moduleId);
        return entry == null ? null : entry.getData();
    }

    /** Returns a fresh copy of the installed module item stack, or null when absent/stackless. */
    public static ItemStack getStack(ItemStack stack, String moduleId) {
        NeuralModuleEntry entry = find(stack, moduleId);
        return entry == null ? null : entry.getStack();
    }

    /**
     * Atomically replaces only the installed item stack of one stored module entry while preserving its other fields
     * and all unrelated entries. Returns false for invalid IDs, absent modules, unsupported schemas, null stacks or
     * rejected stack tags.
     */
    public static boolean setStack(ItemStack stack, String moduleId, ItemStack moduleStack) {
        if (stack == null || !NeuralModuleId.isValid(moduleId) || moduleStack == null) {
            return false;
        }
        if (containerState(stack) != ContainerState.SUPPORTED) {
            return false;
        }
        List<NeuralModuleEntry> entries = readEntries(stack);
        for (int i = 0; i < entries.size(); i++) {
            if (moduleId.equals(
                entries.get(i)
                    .getId())) {
                NeuralModuleEntry updated = entries.get(i)
                    .withStack(moduleStack);
                if (!NeuralModuleEntry.isValidStackTag(updated.stackNbtInternal())) {
                    return false;
                }
                entries.set(i, updated);
                return write(stack, entries);
            }
        }
        return false;
    }

    /**
     * Atomically writes the complete ordered candidate module list. Returns false and leaves item NBT untouched when
     * the stack is null, the container schema is unsupported, the candidate is null/invalid/oversized/duplicated or
     * exceeds {@link Config#neuralMaxModules}.
     */
    public static boolean write(ItemStack stack, List<NeuralModuleEntry> entries) {
        if (stack == null || entries == null) {
            return false;
        }
        if (containerState(stack) == ContainerState.UNSUPPORTED) {
            return false;
        }
        int maxModules = Math.max(0, Config.neuralMaxModules);
        int maxDataBytes = Math.max(0, Config.neuralMaxModuleDataBytes);
        if (entries.size() > maxModules) {
            return false;
        }
        List<NeuralModuleEntry> validated = new ArrayList<>(entries.size());
        Set<String> seen = new HashSet<>();
        for (NeuralModuleEntry entry : entries) {
            if (entry == null || !NeuralModuleId.isValid(entry.getId()) || !seen.add(entry.getId())) {
                return false;
            }
            if (!NeuralModuleEntry.isValidStackTag(entry.stackNbtInternal())) {
                return false;
            }
            NBTTagCompound data = entry.dataInternal();
            if (data != null && serializedSize(data) > maxDataBytes) {
                return false;
            }
            validated.add(entry);
        }
        if (validated.isEmpty()) {
            NeuralNbt.setModules(stack, null);
            return true;
        }
        NBTTagCompound modules = new NBTTagCompound();
        modules.setInteger(SCHEMA_TAG, SCHEMA_VERSION);
        NBTTagList slots = new NBTTagList();
        for (NeuralModuleEntry entry : validated) {
            slots.appendTag(entry.toNbt());
        }
        modules.setTag(SLOTS_TAG, slots);
        NeuralNbt.setModules(stack, modules);
        return true;
    }

    /** Installs one module entry if its ID is not already present and capacity/limits allow. Atomic. */
    public static boolean install(ItemStack stack, NeuralModuleEntry entry) {
        if (stack == null || entry == null || !NeuralModuleId.isValid(entry.getId())) {
            return false;
        }
        if (containerState(stack) == ContainerState.UNSUPPORTED) {
            return false;
        }
        List<NeuralModuleEntry> entries = readEntries(stack);
        for (NeuralModuleEntry existing : entries) {
            if (existing.getId()
                .equals(entry.getId())) {
                return false;
            }
        }
        if (entries.size() >= Math.max(0, Config.neuralMaxModules)) {
            return false;
        }
        entries.add(entry);
        return write(stack, entries);
    }

    public static boolean install(ItemStack stack, String moduleId, ItemStack moduleStack, NBTTagCompound data) {
        return install(stack, new NeuralModuleEntry(moduleId, moduleStack, data));
    }

    public static boolean add(ItemStack stack, NeuralModuleEntry entry) {
        return install(stack, entry);
    }

    /** Removes one module entry and its data, pruning the modules tag when the last entry is removed. Atomic. */
    public static boolean remove(ItemStack stack, String moduleId) {
        if (stack == null || !NeuralModuleId.isValid(moduleId)) {
            return false;
        }
        if (containerState(stack) != ContainerState.SUPPORTED) {
            return false;
        }
        List<NeuralModuleEntry> entries = readEntries(stack);
        boolean removed = false;
        for (int i = 0; i < entries.size(); i++) {
            if (moduleId.equals(
                entries.get(i)
                    .getId())) {
                entries.remove(i);
                removed = true;
                break;
            }
        }
        if (!removed) {
            return false;
        }
        return write(stack, entries);
    }

    public static boolean removeModule(ItemStack stack, String moduleId) {
        return remove(stack, moduleId);
    }

    /** Clears all module entries while preserving unsupported schemas and other item NBT. */
    public static boolean clear(ItemStack stack) {
        return write(stack, Collections.<NeuralModuleEntry>emptyList());
    }

    /**
     * Atomically updates the bounded data compound of an installed module. Null data clears the data field. Returns
     * false without mutating item NBT when the module is absent, the schema is unsupported or data is oversized.
     */
    public static boolean setData(ItemStack stack, String moduleId, NBTTagCompound data) {
        if (stack == null || !NeuralModuleId.isValid(moduleId)) {
            return false;
        }
        if (containerState(stack) != ContainerState.SUPPORTED) {
            return false;
        }
        int maxDataBytes = Math.max(0, Config.neuralMaxModuleDataBytes);
        if (data != null && serializedSize(data) > maxDataBytes) {
            return false;
        }
        List<NeuralModuleEntry> entries = readEntries(stack);
        for (int i = 0; i < entries.size(); i++) {
            if (moduleId.equals(
                entries.get(i)
                    .getId())) {
                entries.set(
                    i,
                    entries.get(i)
                        .withData(data));
                return write(stack, entries);
            }
        }
        return false;
    }

    public static boolean updateData(ItemStack stack, String moduleId, NBTTagCompound data) {
        return setData(stack, moduleId, data);
    }

    private static ContainerState containerState(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return ContainerState.ABSENT;
        }
        NBTTagCompound root = NeuralNbt.getRoot(stack);
        if (root == null || !root.hasKey(NeuralNbt.MODULES_TAG)) {
            return ContainerState.ABSENT;
        }
        if (!root.hasKey(NeuralNbt.MODULES_TAG, 10)) {
            return ContainerState.UNSUPPORTED;
        }
        NBTTagCompound modules = root.getCompoundTag(NeuralNbt.MODULES_TAG);
        if (!modules.hasKey(SCHEMA_TAG, 3)) {
            return ContainerState.UNSUPPORTED;
        }
        return modules.getInteger(SCHEMA_TAG) == SCHEMA_VERSION ? ContainerState.SUPPORTED : ContainerState.UNSUPPORTED;
    }
}
