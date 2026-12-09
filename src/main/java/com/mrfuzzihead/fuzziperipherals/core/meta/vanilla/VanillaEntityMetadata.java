package com.mrfuzzihead.fuzziperipherals.core.meta.vanilla;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.core.generic.InventoryAdapter;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadataProvider;

/** OpenPeripheral-compatible metadata for vanilla entities. */
public final class VanillaEntityMetadata implements EntityMetadataProvider {

    @Override
    public void addDetails(Entity entity, Map<Object, Object> details) {
        if (entity == null || details == null) {
            return;
        }
        if (entity instanceof EntityItem) {
            safe(() -> addItem((EntityItem) entity, details));
        }
        if (entity instanceof EntityPainting) {
            safe(() -> addPainting((EntityPainting) entity, details));
        }
        if (entity instanceof EntityItemFrame) {
            safe(() -> addItemFrame((EntityItemFrame) entity, details));
        }
        if (entity instanceof EntityBat) {
            safe(() -> addBat((EntityBat) entity, details));
        }
        if (entity instanceof EntityCreeper) {
            safe(() -> addCreeper((EntityCreeper) entity, details));
        }
        if (entity instanceof EntityHorse) {
            safe(() -> addHorse((EntityHorse) entity, details));
        }
        if (entity instanceof EntityLivingBase) {
            safe(() -> addLiving((EntityLivingBase) entity, details));
        }
        if (entity instanceof EntityPig) {
            safe(() -> addPig((EntityPig) entity, details));
        }
        if (entity instanceof EntityPlayer) {
            safe(() -> addPlayer((EntityPlayer) entity, details));
        }
        if (entity instanceof EntitySheep) {
            safe(() -> addSheep((EntitySheep) entity, details));
        }
        if (entity instanceof EntityTameable) {
            safe(() -> addTameable((EntityTameable) entity, details));
        }
        if (entity instanceof EntityVillager) {
            safe(() -> addVillager((EntityVillager) entity, details));
        }
        if (entity instanceof EntityWitch) {
            safe(() -> addWitch((EntityWitch) entity, details));
        }
        if (entity instanceof EntityWolf) {
            safe(() -> addWolf((EntityWolf) entity, details));
        }
        if (entity instanceof EntityZombie) {
            safe(() -> addZombie((EntityZombie) entity, details));
        }
        if (entity instanceof IBossDisplayData) {
            safe(() -> addBoss((IBossDisplayData) entity, details));
        }
    }

    private static void safe(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | LinkageError ignored) {
            // Optional metadata must not break a sensor scan or another provider.
        }
    }

    static void addItem(EntityItem entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("stack", entity.getEntityItem());
        result.put("age", entity.age);
        result.put("lifespan", entity.lifespan);
        details.put("item", result);
    }

    static void addPainting(EntityPainting entity, Map<Object, Object> details) {
        if (entity.art == null) {
            return;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("title", entity.art.title);
        result.put("width", entity.art.sizeX / 16);
        result.put("height", entity.art.sizeY / 16);
        details.put("painting", result);
    }

    static void addItemFrame(EntityItemFrame entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("item", entity.getDisplayedItem());
        result.put("rotation", entity.getRotation());
        details.put("item_frame", result);
    }

    static void addBat(EntityBat entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("isHanging", entity.getIsBatHanging());
        details.put("bat", result);
    }

    static void addCreeper(EntityCreeper entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("isCharged", entity.getPowered());
        details.put("creeper", result);
    }

    static void addHorse(EntityHorse entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("eatingHaystack", entity.isEatingHaystack());
        result.put("hasReproduced", entity.getHasReproduced());
        result.put("bred", entity.func_110205_ce());
        result.put("horseType", entity.getHorseType());
        result.put("horseVariant", entity.getHorseVariant());
        result.put("horseTemper", entity.getTemper());
        result.put("horseTame", entity.isTame());
        result.put("ownerUUID", entity.func_152119_ch());
        boolean chested = entity.isChested();
        result.put("chestedHorse", chested);
        if (chested) {
            IInventory chest = horseChest(entity);
            if (chest != null) {
                result.put("chest", inventory(chest));
            }
        }
        details.put("horse", result);
    }

    static IInventory horseChest(EntityHorse horse) {
        try {
            Field field = EntityHorse.class.getDeclaredField("horseChest");
            field.setAccessible(true);
            Object value = field.get(horse);
            return value instanceof IInventory ? (IInventory) value : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    static void addLiving(EntityLivingBase entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();

        Map<Object, Object> armor = new LinkedHashMap<>();
        armor.put("boots", entity.getEquipmentInSlot(1));
        armor.put("leggings", entity.getEquipmentInSlot(2));
        armor.put("chestplate", entity.getEquipmentInSlot(3));
        armor.put("helmet", entity.getEquipmentInSlot(4));
        result.put("armor", armor);
        result.put("heldItem", entity.getEquipmentInSlot(0));

        Map<Object, Object> potionEffects = new LinkedHashMap<>();
        Collection<PotionEffect> active = entity.getActivePotionEffects();
        int index = 1;
        if (active != null) {
            for (PotionEffect effect : active) {
                potionEffects.put(index++, effect.getEffectName());
            }
        }
        result.put("potionEffects", potionEffects);

        result.put("health", entity.getHealth());
        result.put("maxHealth", entity.getMaxHealth());
        result.put("isAirborne", entity.isAirBorne);
        result.put("isBurning", entity.isBurning());
        result.put("isAlive", entity.isEntityAlive());
        result.put("isInWater", entity.isInWater());
        result.put("isOnLadder", entity.isOnLadder());
        result.put("isSleeping", entity.isPlayerSleeping());
        result.put("isRiding", entity.isRiding());
        result.put("isSneaking", entity.isSneaking());
        result.put("isSprinting", entity.isSprinting());
        result.put("isWet", entity.isWet());
        result.put("isChild", entity.isChild());
        result.put("isDead", entity.isDead);
        result.put("yaw", entity.rotationYaw);
        result.put("pitch", entity.rotationPitch);
        result.put("yawHead", entity.rotationYawHead);
        result.put("lookingAt", lookingAt(entity));
        result.put("potion_effects", potionEffectList(active));
        details.put("living", result);
    }

    static Map<Object, Object> lookingAt(EntityLivingBase entity) {
        World world = entity.worldObj;
        if (world == null) {
            return null;
        }
        Vec3 start = Vec3.createVectorHelper(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ);
        Vec3 look = entity.getLook(1.0F);
        Vec3 end = start.addVector(look.xCoord * 10.0D, look.yCoord * 10.0D, look.zCoord * 10.0D);
        MovingObjectPosition hit = world.rayTraceBlocks(start, end);
        if (hit == null) {
            return null;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            result.put("type", "block");
            Map<Object, Object> position = new LinkedHashMap<>();
            position.put("x", hit.blockX);
            position.put("y", hit.blockY);
            position.put("z", hit.blockZ);
            result.put("position", position);
        } else if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && hit.entityHit != null) {
            result.put("type", "entity");
            result.put("id", hit.entityHit.getEntityId());
        }
        return result;
    }

    static List<Map<Object, Object>> potionEffectList(Collection<PotionEffect> active) {
        List<Map<Object, Object>> result = new ArrayList<>();
        if (active == null) {
            return result;
        }
        for (PotionEffect effect : active) {
            Map<Object, Object> entry = new LinkedHashMap<>();
            entry.put("duration", effect.getDuration() / 20);
            entry.put("amplifier", effect.getAmplifier());
            entry.put("is_ambient", effect.getIsAmbient());
            entry.put("effect", VanillaItemMetadata.potionInfo(effect.getPotionID()));
            result.add(entry);
        }
        return result;
    }

    static void addPig(EntityPig entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("isSaddled", entity.getSaddled());
        details.put("pig", result);
    }

    static void addPlayer(EntityPlayer entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        if (entity.inventory != null) {
            result.put("inventory", inventory(entity.inventory));
        }
        result.put("isAirBorne", entity.isAirBorne);
        result.put("isBlocking", entity.isBlocking());
        result.put("profile", entity.getGameProfile());
        result.put(
            "foodLevel",
            entity.getFoodStats()
                .getFoodLevel());
        result.put("isCreativeMode", entity.capabilities.isCreativeMode);
        Map<Object, Object> experience = new LinkedHashMap<>();
        experience.put("level", entity.experienceLevel);
        experience.put("levelProgress", entity.experience);
        experience.put("nextLevelXp", entity.xpBarCap());
        result.put("experience", experience);
        details.put("player", result);
    }

    static void addSheep(EntitySheep entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("sheepColor", entity.getFleeceColor());
        result.put("isSheared", entity.getSheared());
        details.put("sheep", result);
    }

    static void addTameable(EntityTameable entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        boolean tamed = entity.isTamed();
        result.put("isTamed", tamed);
        if (tamed) {
            result.put("isSitting", entity.isSitting());
            result.put("ownerUUID", entity.func_152113_b());
        }
        details.put("tameable", result);
    }

    static void addVillager(EntityVillager entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("profession", entity.getProfession());
        result.put("isMating", entity.isMating());
        result.put("isPlaying", entity.isPlaying());
        boolean trading = entity.isTrading();
        result.put("isTrading", trading);
        if (trading && entity.getCustomer() != null) {
            result.put(
                "customer",
                entity.getCustomer()
                    .getGameProfile());
        }
        details.put("villager", result);
    }

    static void addWitch(EntityWitch entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("isAggressive", entity.getAggressive());
        details.put("witch", result);
    }

    static void addWolf(EntityWolf entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("isShaking", entity.getWolfShaking());
        result.put("isAngry", entity.isAngry());
        result.put("collarColor", entity.getCollarColor());
        details.put("wolf", result);
    }

    static void addZombie(EntityZombie entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("isVillagerZombie", entity.isVillager());
        result.put("convertingToVillager", entity.isConverting());
        details.put("zombie", result);
    }

    static void addBoss(IBossDisplayData entity, Map<Object, Object> details) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put(
            "name",
            entity.func_145748_c_()
                .getUnformattedText());
        result.put("health", entity.getHealth());
        result.put("maxHealth", entity.getMaxHealth());
        details.put("boss", result);
    }

    static Map<Object, Object> inventory(IInventory inventory) {
        Map<Object, Object> result = new LinkedHashMap<>();
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null) {
                result.put(slot + 1, InventoryAdapter.itemDetail(stack));
            }
        }
        return result;
    }
}
