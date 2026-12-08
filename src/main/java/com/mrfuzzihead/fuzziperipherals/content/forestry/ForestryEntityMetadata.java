package com.mrfuzzihead.fuzziperipherals.content.forestry;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;

import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadataProvider;

import forestry.apiculture.entities.EntityBee;
import forestry.lepidopterology.entities.EntityButterfly;

/** Read-only bee and butterfly individual metadata for sensor entity results. */
public final class ForestryEntityMetadata implements EntityMetadataProvider {

    @Override
    public void addDetails(Entity entity, Map<Object, Object> details) {
        if (entity instanceof EntityBee) {
            EntityBee bee = (EntityBee) entity;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put(
                "type",
                bee.getType() == null ? ""
                    : bee.getType()
                        .name());
            data.put("individual", ForestryIndividualUtils.describe(bee.getBee()));
            details.put("bee", data);
        } else if (entity instanceof EntityButterfly) {
            EntityButterfly butterfly = (EntityButterfly) entity;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("individual", ForestryIndividualUtils.describe(butterfly.getButterfly()));
            data.put("exhaustion", butterfly.getExhaustion());
            details.put("butterfly", data);
        }
    }
}
