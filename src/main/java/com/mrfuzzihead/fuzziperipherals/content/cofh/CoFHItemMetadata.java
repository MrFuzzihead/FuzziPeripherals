package com.mrfuzzihead.fuzziperipherals.content.cofh;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import cofh.api.energy.IEnergyContainerItem;
import cofh.api.item.IAugmentItem;
import cofh.api.item.IEmpowerableItem;
import cofh.api.item.IInventoryContainerItem;
import cofh.api.item.IMultiModeItem;

/** CoFH item energy, augment, empowerable, container and mode metadata. */
public final class CoFHItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (item instanceof IEnergyContainerItem) {
            IEnergyContainerItem energy = (IEnergyContainerItem) item;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("energyStored", energy.getEnergyStored(stack));
            data.put("maxEnergyStored", energy.getMaxEnergyStored(stack));
            details.put("energy_te", data);
        }
        if (item instanceof IAugmentItem) {
            IAugmentItem augment = (IAugmentItem) item;
            Map<Object, Object> data = new LinkedHashMap<>();
            if (augment.getAugmentTypes(stack) != null) {
                for (String type : augment.getAugmentTypes(stack)) {
                    if (type != null) {
                        data.put(type, augment.getAugmentLevel(stack, type));
                    }
                }
            }
            details.put("augumented", data);
            details.put("augmented", data);
        }
        if (item instanceof IEmpowerableItem) {
            details.put("empowered", ((IEmpowerableItem) item).isEmpowered(stack));
        }
        if (item instanceof IInventoryContainerItem) {
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("size", ((IInventoryContainerItem) item).getSizeInventory(stack));
            details.put("container", data);
        }
        if (item instanceof IMultiModeItem) {
            IMultiModeItem multi = (IMultiModeItem) item;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("mode", multi.getMode(stack));
            data.put("modes", multi.getNumModes(stack));
            details.put("multi_mode", data);
        }
    }
}
