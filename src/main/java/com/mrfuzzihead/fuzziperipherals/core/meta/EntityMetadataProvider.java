package com.mrfuzzihead.fuzziperipherals.core.meta;

import java.util.Map;

import net.minecraft.entity.Entity;

/** Optional contributor of extra fields to sensor entity tables. */
public interface EntityMetadataProvider {

    void addDetails(Entity entity, Map<Object, Object> details);
}
