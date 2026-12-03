package com.mrfuzzihead.fuzziperipherals.core.util;

import java.util.Locale;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.StatCollector;

/**
 * Friendly, stable naming for entities and blocks exposed through Lua.
 *
 * <p>
 * The runtime display name is allowed to be a custom name ("Robert"), while
 * {@code defaultName} stays the underlying type name ("Skeleton"). The registry-style
 * {@code entityType} and {@code mod} fields are stable even when the entity is renamed.
 * </p>
 */
public final class EntityNames {

    private EntityNames() {}

    public static void putEntity(Map<Object, Object> data, Entity entity) {
        String raw = EntityList.getEntityString(entity);
        if (raw == null || raw.isEmpty()) {
            raw = entity.getClass()
                .getSimpleName();
            if (raw.startsWith("Entity")) {
                raw = raw.substring("Entity".length());
            }
        }

        String namespace = "minecraft";
        String path = raw;
        int colon = raw.indexOf(':');
        int dot = raw.indexOf('.');
        int separator = colon >= 0 ? colon : dot;
        if (separator > 0 && separator + 1 < raw.length()) {
            namespace = raw.substring(0, separator);
            path = raw.substring(separator + 1);
        }

        String normalizedPath = path.toLowerCase(Locale.ENGLISH);
        String defaultName = translateDefault(entity, namespace, path);
        boolean custom = entity instanceof EntityLiving && ((EntityLiving) entity).hasCustomNameTag();

        data.put("entityType", namespace + ":" + normalizedPath);
        data.put("mod", namespace);
        data.put("entityName", defaultName);
        data.put("displayName", entity.getCommandSenderName());
        data.put("customName", custom);
        data.put(
            "class",
            entity.getClass()
                .getName());
    }

    public static void putBlock(Map<Object, Object> data, Block block) {
        String name = Block.blockRegistry.getNameForObject(block);
        if (name == null || name.isEmpty()) {
            name = block.getClass()
                .getName();
        }
        int colon = name.indexOf(':');
        data.put("block", name);
        data.put("mod", colon > 0 ? name.substring(0, colon) : "minecraft");
        data.put("displayName", StatCollector.translateToLocal(block.getUnlocalizedName() + ".name"));
    }

    private static String translateDefault(Entity entity, String namespace, String path) {
        String[] keys = new String[] { "entity." + path + ".name", "entity." + namespace + "." + path + ".name",
            "entity." + namespace + ":" + path + ".name" };
        for (String key : keys) {
            if (StatCollector.canTranslate(key)) {
                return StatCollector.translateToLocal(key);
            }
        }
        // Vanilla/Forge entities often override getCommandSenderName() for their default name.
        if (!(entity instanceof EntityLiving) || !((EntityLiving) entity).hasCustomNameTag()) {
            return entity.getCommandSenderName();
        }
        return path;
    }
}
