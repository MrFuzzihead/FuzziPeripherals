package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * One bounded neural module entry stored under the neural item's {@code fuzziperipherals_neural.modules}
 * container. It carries the stable module ID, an optional defensive copy of the installation item stack via
 * {@link ItemStack#writeToNBT}/{@link ItemStack#loadItemStackFromNBT}, and optional bounded module data.
 *
 * <p>
 * Internal K0 seam for the neural module subsystem; not a stable addon API.
 * </p>
 */
public final class NeuralModuleEntry {

    static final String ID_TAG = "id";
    static final String STACK_TAG = "stack";
    static final String DATA_TAG = "data";

    private final String id;
    private final NBTTagCompound stackTag;
    private final NBTTagCompound data;

    public NeuralModuleEntry(String id, ItemStack stack, NBTTagCompound data) {
        this(id, serializeStack(stack), data, true);
    }

    private NeuralModuleEntry(String id, NBTTagCompound stackTag, NBTTagCompound data, boolean copy) {
        this.id = id;
        this.stackTag = copyCompound(stackTag);
        this.data = copyCompound(data);
    }

    static NeuralModuleEntry fromRaw(String id, NBTTagCompound stackTag, NBTTagCompound data) {
        return new NeuralModuleEntry(id, stackTag, data, true);
    }

    static NBTTagCompound serializeStack(ItemStack stack) {
        if (stack == null) {
            return null;
        }
        NBTTagCompound tag = new NBTTagCompound();
        stack.writeToNBT(tag);
        return tag;
    }

    static boolean isValidStackTag(NBTTagCompound stackTag) {
        if (stackTag == null) {
            return true;
        }
        try {
            return ItemStack.loadItemStackFromNBT(copyCompound(stackTag)) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    static NBTTagCompound copyCompound(NBTTagCompound tag) {
        return tag == null ? null : (NBTTagCompound) tag.copy();
    }

    public String getId() {
        return id;
    }

    /** Returns the installation item stack as a fresh copy, or null when none is stored. */
    public ItemStack getStack() {
        if (stackTag == null) {
            return null;
        }
        try {
            return ItemStack.loadItemStackFromNBT(copyCompound(stackTag));
        } catch (RuntimeException e) {
            return null;
        }
    }

    public ItemStack getModuleStack() {
        return getStack();
    }

    /** Raw installation stack NBT as a defensive copy, or null. */
    public NBTTagCompound getStackNbt() {
        return copyCompound(stackTag);
    }

    /** Returns a defensive copy of the bounded module data compound, or null when absent. */
    public NBTTagCompound getData() {
        return copyCompound(data);
    }

    public NeuralModuleEntry withData(NBTTagCompound newData) {
        return new NeuralModuleEntry(id, stackTag, newData, true);
    }

    public NeuralModuleEntry withStack(ItemStack stack) {
        return new NeuralModuleEntry(id, serializeStack(stack), data, true);
    }

    NBTTagCompound stackNbtInternal() {
        return stackTag;
    }

    NBTTagCompound dataInternal() {
        return data;
    }

    NBTTagCompound toNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        if (id != null) {
            tag.setString(ID_TAG, id);
        }
        if (stackTag != null) {
            tag.setTag(STACK_TAG, copyCompound(stackTag));
        }
        if (data != null) {
            tag.setTag(DATA_TAG, copyCompound(data));
        }
        return tag;
    }

    static NeuralModuleEntry parse(NBTTagCompound tag, int maxDataBytes) {
        if (tag == null || !tag.hasKey(ID_TAG, 8)) {
            return null;
        }
        String id = tag.getString(ID_TAG);
        if (!NeuralModuleId.isValid(id)) {
            return null;
        }
        NBTTagCompound parsedStack = null;
        if (tag.hasKey(STACK_TAG)) {
            if (!tag.hasKey(STACK_TAG, 10)) {
                return null;
            }
            parsedStack = copyCompound(tag.getCompoundTag(STACK_TAG));
            if (!isValidStackTag(parsedStack)) {
                return null;
            }
        }
        NBTTagCompound parsedData = null;
        if (tag.hasKey(DATA_TAG)) {
            if (!tag.hasKey(DATA_TAG, 10)) {
                return null;
            }
            parsedData = copyCompound(tag.getCompoundTag(DATA_TAG));
            if (NeuralModuleStorage.serializedSize(parsedData) > Math.max(0, maxDataBytes)) {
                return null;
            }
        }
        return new NeuralModuleEntry(id, parsedStack, parsedData, true);
    }
}
