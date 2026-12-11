package com.mrfuzzihead.fuzziperipherals.content.computercraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import dan200.computercraft.shared.computer.items.IComputerItem;

/** Computer and turtle item metadata compatible with OpenPeripheral. */
public final class ComputerItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (!(item instanceof IComputerItem)) {
            return;
        }
        IComputerItem computer = (IComputerItem) item;
        Map<Object, Object> result = new LinkedHashMap<>();
        int id = computer.getComputerID(stack);
        if (id >= 0) {
            result.put("id", id);
            String label = computer.getLabel(stack);
            result.put("label", label == null ? "" : label);
        }
        result.put(
            "type",
            computer.getFamily(stack) == null ? ""
                : computer.getFamily(stack)
                    .name());
        details.put("computer", result);
    }
}
