package com.mrfuzzihead.fuzziperipherals.core.meta;

import java.util.Map;

import net.minecraft.item.ItemStack;

/** Optional contributor of extra fields to inventory item-detail tables. */
public interface ItemMetadataProvider {

    void addDetails(ItemStack stack, Map<Object, Object> details);
}
