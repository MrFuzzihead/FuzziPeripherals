package com.mrfuzzihead.fuzziperipherals.content.cofh;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.tileentity.IAugmentable;

/** Read-only CoFH augment slots and active status. */
@Asynchronous
@PeripheralTypeId("cofh_augmentable")
@FeatureGroup("fuzziperipherals-cofh")
public final class CoFHAugmentableAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IAugmentable.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_cofh_augmentable";
    }

    @ScriptCallable(
        name = "getAugmentSlots",
        description = "Installed augment stacks.",
        returnTypes = { ReturnType.TABLE })
    public List<ItemStack> getAugmentSlots(IAugmentable augmentable) {
        List<ItemStack> result = new ArrayList<>();
        ItemStack[] slots = augmentable.getAugmentSlots();
        if (slots != null) {
            for (ItemStack stack : slots) {
                if (stack != null) {
                    result.add(stack);
                }
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getAugmentStatus",
        description = "Whether each augment slot is active.",
        returnTypes = { ReturnType.TABLE })
    public List<Boolean> getAugmentStatus(IAugmentable augmentable) {
        List<Boolean> result = new ArrayList<>();
        boolean[] status = augmentable.getAugmentStatus();
        if (status != null) {
            for (boolean value : status) {
                result.add(value);
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getAugmentInfo",
        description = "Augment slot contents and active status.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAugmentInfo(IAugmentable augmentable) {
        List<Map<Object, Object>> result = new ArrayList<>();
        ItemStack[] slots = augmentable.getAugmentSlots();
        boolean[] status = augmentable.getAugmentStatus();
        int size = slots == null ? 0 : slots.length;
        for (int i = 0; i < size; i++) {
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("slot", i + 1);
            data.put("stack", slots[i]);
            data.put("active", status != null && i < status.length && status[i]);
            result.add(data);
        }
        return result;
    }
}
