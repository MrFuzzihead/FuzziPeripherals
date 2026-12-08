package com.mrfuzzihead.fuzziperipherals.core.meta;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class EntityMetadataTest {

    @Test
    void providersContributeAndFailuresAreIsolated() {
        EntityMetadata.register((entity, details) -> details.put("test_provider", "ok"));
        EntityMetadata.register((entity, details) -> { throw new IllegalStateException("optional provider failure"); });

        Entity entity = Mockito.mock(Entity.class);
        Map<Object, Object> details = new LinkedHashMap<>();
        assertDoesNotThrow(() -> EntityMetadata.append(entity, details));
        assertEquals("ok", details.get("test_provider"));
    }
}
