package com.mrfuzzihead.fuzziperipherals.core.meta;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.Entity;

/** Registry for optional entity metadata providers, kept free of optional-mod classes. */
public final class EntityMetadata {

    private static final List<EntityMetadataProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    private EntityMetadata() {}

    public static void register(EntityMetadataProvider provider) {
        if (provider != null) {
            PROVIDERS.add(provider);
        }
    }

    public static void append(Entity entity, Map<Object, Object> details) {
        if (entity == null || details == null) {
            return;
        }
        for (EntityMetadataProvider provider : PROVIDERS) {
            try {
                provider.addDetails(entity, details);
            } catch (RuntimeException ignored) {
                // Optional metadata must never break a sensor scan.
            }
        }
    }
}
