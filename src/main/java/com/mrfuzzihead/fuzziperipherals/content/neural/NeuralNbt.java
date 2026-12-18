package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Namespaced item NBT contract for the item-hosted neural interface computer and Brain bauble. */
public final class NeuralNbt {

    public static final String ROOT_TAG = "fuzziperipherals_neural";
    public static final String HOST_ID_TAG = "hostId";
    public static final String OWNER_TAG = "owner";
    public static final String OWNER_NAME_TAG = "ownerName";
    public static final String COMPUTER_ID_TAG = "computerId";
    public static final String INSTANCE_ID_TAG = "instanceId";
    public static final String SESSION_ID_TAG = "sessionId";
    public static final String LABEL_TAG = "label";
    /** Reserved for the future lightweight module/addon seam; absent or empty in N1. */
    public static final String MODULES_TAG = "modules";

    public static final int MAX_LABEL_LENGTH = 32;

    private NeuralNbt() {}

    /** Returns the neural compound without creating one, or null when absent. */
    public static NBTTagCompound getRoot(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return null;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(ROOT_TAG, 10)) {
            return null;
        }
        return tag.getCompoundTag(ROOT_TAG);
    }

    private static NBTTagCompound getOrCreateRoot(ItemStack stack) {
        if (stack == null) {
            return null;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        NBTTagCompound root = tag.getCompoundTag(ROOT_TAG);
        tag.setTag(ROOT_TAG, root);
        return root;
    }

    public static UUID getHostId(ItemStack stack) {
        return parseUuid(getString(stack, HOST_ID_TAG));
    }

    public static void setHostId(ItemStack stack, UUID hostId) {
        setUuid(stack, HOST_ID_TAG, hostId);
    }

    public static UUID getOwner(ItemStack stack) {
        return parseUuid(getString(stack, OWNER_TAG));
    }

    public static void setOwner(ItemStack stack, UUID owner) {
        setUuid(stack, OWNER_TAG, owner);
    }

    public static String getOwnerName(ItemStack stack) {
        return normalizeLabel(getString(stack, OWNER_NAME_TAG));
    }

    public static void setOwnerName(ItemStack stack, String ownerName) {
        String normalized = normalizeLabel(ownerName);
        if (normalized == null) {
            remove(stack, OWNER_NAME_TAG);
            return;
        }
        NBTTagCompound root = getOrCreateRoot(stack);
        if (root != null) {
            root.setString(OWNER_NAME_TAG, normalized);
        }
    }

    public static boolean hasComputerId(ItemStack stack) {
        return getComputerId(stack) > 0;
    }

    public static int getComputerId(ItemStack stack) {
        NBTTagCompound root = getRoot(stack);
        if (root == null || !root.hasKey(COMPUTER_ID_TAG, 3)) {
            return -1;
        }
        int id = root.getInteger(COMPUTER_ID_TAG);
        return id > 0 ? id : -1;
    }

    public static void setComputerId(ItemStack stack, int computerId) {
        if (computerId > 0) {
            NBTTagCompound root = getOrCreateRoot(stack);
            if (root != null) {
                root.setInteger(COMPUTER_ID_TAG, computerId);
            }
        } else {
            remove(stack, COMPUTER_ID_TAG);
        }
    }

    public static boolean hasInstanceId(ItemStack stack) {
        return getInstanceId(stack) >= 0;
    }

    /** Returns the persisted instance id, or -1 when absent/invalid. Instance id 0 is valid. */
    public static int getInstanceId(ItemStack stack) {
        NBTTagCompound root = getRoot(stack);
        if (root == null || !root.hasKey(INSTANCE_ID_TAG, 3)) {
            return -1;
        }
        int instanceId = root.getInteger(INSTANCE_ID_TAG);
        return instanceId >= 0 ? instanceId : -1;
    }

    public static void setInstanceId(ItemStack stack, int instanceId) {
        if (instanceId >= 0) {
            NBTTagCompound root = getOrCreateRoot(stack);
            if (root != null) {
                root.setInteger(INSTANCE_ID_TAG, instanceId);
            }
        } else {
            remove(stack, INSTANCE_ID_TAG);
        }
    }

    public static boolean hasSessionId(ItemStack stack) {
        NBTTagCompound root = getRoot(stack);
        return root != null && root.hasKey(SESSION_ID_TAG, 3);
    }

    public static int getSessionId(ItemStack stack) {
        NBTTagCompound root = getRoot(stack);
        return root == null || !root.hasKey(SESSION_ID_TAG, 3) ? 0 : root.getInteger(SESSION_ID_TAG);
    }

    public static void setSessionId(ItemStack stack, int sessionId) {
        NBTTagCompound root = getOrCreateRoot(stack);
        if (root != null) {
            root.setInteger(SESSION_ID_TAG, sessionId);
        }
    }

    public static String getLabel(ItemStack stack) {
        return normalizeLabel(getString(stack, LABEL_TAG));
    }

    public static void setLabel(ItemStack stack, String label) {
        String normalized = normalizeLabel(label);
        if (normalized == null) {
            remove(stack, LABEL_TAG);
            return;
        }
        NBTTagCompound root = getOrCreateRoot(stack);
        if (root != null) {
            root.setString(LABEL_TAG, normalized);
        }
    }

    /** Returns a defensive copy of the reserved module compound, or null when absent. */
    public static NBTTagCompound getModules(ItemStack stack) {
        NBTTagCompound root = getRoot(stack);
        if (root == null || !root.hasKey(MODULES_TAG, 10)) {
            return null;
        }
        return (NBTTagCompound) root.getCompoundTag(MODULES_TAG)
            .copy();
    }

    public static void setModules(ItemStack stack, NBTTagCompound modules) {
        if (modules == null) {
            remove(stack, MODULES_TAG);
            return;
        }
        NBTTagCompound root = getOrCreateRoot(stack);
        if (root != null) {
            root.setTag(MODULES_TAG, modules.copy());
        }
    }

    /** Clears runtime-only instance/session tags while preserving hostId, owner, computerId and label. */
    public static void clearRuntimeIds(ItemStack stack) {
        NBTTagCompound root = getRoot(stack);
        if (root != null) {
            root.removeTag(INSTANCE_ID_TAG);
            root.removeTag(SESSION_ID_TAG);
        }
    }

    public static void clear(ItemStack stack) {
        if (stack != null && stack.hasTagCompound()) {
            NBTTagCompound tag = stack.getTagCompound();
            if (tag != null) {
                tag.removeTag(ROOT_TAG);
            }
        }
    }

    static String normalizeLabel(String label) {
        if (label == null) {
            return null;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < label.length() && result.length() < MAX_LABEL_LENGTH; i++) {
            char c = label.charAt(i);
            if (!Character.isISOControl(c)) {
                result.append(c);
            }
        }
        String normalized = result.toString()
            .trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private static String getString(ItemStack stack, String key) {
        NBTTagCompound root = getRoot(stack);
        if (root == null || !root.hasKey(key, 8)) {
            return null;
        }
        return root.getString(key);
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.trim()
            .isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static void setUuid(ItemStack stack, String key, UUID value) {
        if (value == null) {
            remove(stack, key);
            return;
        }
        NBTTagCompound root = getOrCreateRoot(stack);
        if (root != null) {
            root.setString(key, value.toString());
        }
    }

    private static void remove(ItemStack stack, String key) {
        NBTTagCompound root = getRoot(stack);
        if (root != null) {
            root.removeTag(key);
        }
    }
}
