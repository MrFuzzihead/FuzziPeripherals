package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import binnie.extratrees.block.IPlankType;
import binnie.extratrees.block.WoodManager;

/** Adds Extra Trees plank/wood type metadata to inventory item details. */
public final class BinnieWoodMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        try {
            IPlankType type = WoodManager.get(stack);
            if (type == null) {
                return;
            }
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("name", type.getName());
            data.put("description", type.getDescription());
            data.put("color", type.getColor());
            details.put("wood", data);
        } catch (RuntimeException ignored) {
            // Wood metadata is optional and must not break inventory access.
        }
    }
}
