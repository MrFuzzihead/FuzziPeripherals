package com.mrfuzzihead.fuzziperipherals.core.meta;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.item.ItemStack;

/** Registry for optional item metadata providers, kept free of optional-mod classes. */
public final class ItemMetadata {

    private static final List<ItemMetadataProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    private ItemMetadata() {}

    public static void register(ItemMetadataProvider provider) {
        if (provider != null) {
            PROVIDERS.add(provider);
        }
    }

    public static void append(ItemStack stack, Map<Object, Object> details) {
        if (stack == null || details == null) {
            return;
        }
        for (ItemMetadataProvider provider : PROVIDERS) {
            try {
                provider.addDetails(stack, details);
            } catch (RuntimeException ignored) {
                // Optional metadata must never break an inventory method.
            }
        }
    }
}
