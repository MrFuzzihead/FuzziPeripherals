package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import binnie.extrabees.products.EnumHoneyComb;
import binnie.extrabees.products.EnumHoneyDrop;
import binnie.extrabees.products.EnumPropolis;
import binnie.extrabees.products.ItemHoneyComb;
import binnie.extrabees.products.ItemHoneyDrop;
import binnie.extrabees.products.ItemPropolis;

/** Extra Bees comb, propolis and honey-drop metadata. */
public final class BinnieProductMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        try {
            if (item instanceof ItemHoneyComb) {
                EnumHoneyComb comb = EnumHoneyComb.get(stack);
                if (comb != null) {
                    Map<Object, Object> data = new LinkedHashMap<>();
                    data.put("name", comb.getName(stack));
                    data.put("primaryColor", comb.primaryColor);
                    data.put("secondaryColor", comb.secondaryColor);
                    details.put("comb", data);
                }
            } else if (item instanceof ItemPropolis) {
                EnumPropolis propolis = EnumPropolis.get(stack);
                if (propolis != null) {
                    Map<Object, Object> data = new LinkedHashMap<>();
                    data.put("name", propolis.getName(stack));
                    data.put("primaryColor", propolis.primaryColor);
                    data.put("secondaryColor", propolis.secondaryColor);
                    data.put("liquid", propolis.liquidName);
                    details.put("propolis", data);
                }
            } else if (item instanceof ItemHoneyDrop) {
                EnumHoneyDrop drop = EnumHoneyDrop.get(stack);
                if (drop != null) {
                    Map<Object, Object> data = new LinkedHashMap<>();
                    data.put("name", drop.getName(stack));
                    data.put("primaryColor", drop.primaryColor);
                    data.put("secondaryColor", drop.secondaryColor);
                    details.put("honey_drop", data);
                }
            }
        } catch (RuntimeException ignored) {
            // Product metadata is optional and must not break inventory methods.
        }
    }
}
