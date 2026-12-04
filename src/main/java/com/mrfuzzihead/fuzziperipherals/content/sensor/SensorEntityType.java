package com.mrfuzzihead.fuzziperipherals.content.sensor;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityPainting;

/**
 * Entity categories accepted by the sensor. Names are the Lua strings accepted by the adapter.
 */
public enum SensorEntityType {

    MOB(EntityLiving.class),
    MINECART(EntityMinecart.class),
    ITEM(EntityItem.class),
    ITEM_FRAME(EntityItemFrame.class),
    PAINTING(EntityPainting.class);

    public final Class<? extends Entity> entityClass;

    SensorEntityType(Class<? extends Entity> entityClass) {
        this.entityClass = entityClass;
    }
}
