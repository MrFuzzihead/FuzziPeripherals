package com.mrfuzzihead.fuzziperipherals.content.buildcraft;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import buildcraft.api.facades.FacadeType;
import buildcraft.api.facades.IFacadeItem;

/** BuildCraft facade item metadata. */
public final class BuildCraftFacadeMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (!(item instanceof IFacadeItem)) {
            return;
        }
        try {
            IFacadeItem facade = (IFacadeItem) item;
            Map<Object, Object> data = new LinkedHashMap<>();
            FacadeType type = facade.getFacadeType(stack);
            data.put("type", type == null ? "" : type.name());
            Block[] blocks = facade.getBlocksForFacade(stack);
            int[] metas = facade.getMetaValuesForFacade(stack);
            List<Map<Object, Object>> entries = new ArrayList<>();
            int size = blocks == null ? 0 : Math.min(blocks.length, metas == null ? 0 : metas.length);
            for (int i = 0; i < size; i++) {
                if (blocks[i] == null) {
                    continue;
                }
                Map<Object, Object> entry = new LinkedHashMap<>();
                entry.put("block", Block.blockRegistry.getNameForObject(blocks[i]));
                entry.put("meta", metas[i]);
                entries.add(entry);
            }
            data.put("blocks", entries);
            details.put("facade", data);
        } catch (RuntimeException ignored) {
            // Facade metadata is optional and must not break inventory methods.
        }
    }
}
