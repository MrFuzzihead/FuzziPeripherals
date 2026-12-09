package com.mrfuzzihead.fuzziperipherals.core.meta.vanilla;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.DataWatcher;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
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
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.FoodStats;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

class VanillaEntityMetadataTest {

    @Test
    void readsItemPaintingAndFrameMetadata() {
        EntityItem item = mock(EntityItem.class);
        when(item.getEntityItem()).thenReturn(new ItemStack(new Item()));
        item.age = 4;
        item.lifespan = 6000;
        Map<Object, Object> itemDetails = details();
        VanillaEntityMetadata.addItem(item, itemDetails);
        Map<?, ?> itemData = (Map<?, ?>) itemDetails.get("item");
        assertEquals(4, itemData.get("age"));
        assertEquals(6000, itemData.get("lifespan"));
        assertNotNull(itemData.get("stack"));

        EntityPainting painting = mock(EntityPainting.class);
        set(painting, EntityPainting.class, "art", EntityPainting.EnumArt.Kebab);
        Map<Object, Object> paintingDetails = details();
        VanillaEntityMetadata.addPainting(painting, paintingDetails);
        Map<?, ?> paintingData = (Map<?, ?>) paintingDetails.get("painting");
        assertEquals("Kebab", paintingData.get("title"));

        EntityItemFrame frame = mock(EntityItemFrame.class);
        when(frame.getDisplayedItem()).thenReturn(new ItemStack(new Item()));
        when(frame.getRotation()).thenReturn(2);
        Map<Object, Object> frameDetails = details();
        VanillaEntityMetadata.addItemFrame(frame, frameDetails);
        assertEquals(2, ((Map<?, ?>) frameDetails.get("item_frame")).get("rotation"));
    }

    @Test
    void readsSimpleMobMetadata() {
        EntityBat bat = mock(EntityBat.class);
        when(bat.getIsBatHanging()).thenReturn(true);
        Map<Object, Object> batDetails = details();
        VanillaEntityMetadata.addBat(bat, batDetails);
        assertEquals(true, ((Map<?, ?>) batDetails.get("bat")).get("isHanging"));

        EntityCreeper creeper = mock(EntityCreeper.class);
        when(creeper.getPowered()).thenReturn(true);
        Map<Object, Object> creeperDetails = details();
        VanillaEntityMetadata.addCreeper(creeper, creeperDetails);
        assertEquals(true, ((Map<?, ?>) creeperDetails.get("creeper")).get("isCharged"));

        EntityPig pig = mock(EntityPig.class);
        when(pig.getSaddled()).thenReturn(true);
        Map<Object, Object> pigDetails = details();
        VanillaEntityMetadata.addPig(pig, pigDetails);
        assertEquals(true, ((Map<?, ?>) pigDetails.get("pig")).get("isSaddled"));

        EntitySheep sheep = mock(EntitySheep.class);
        when(sheep.getFleeceColor()).thenReturn(3);
        when(sheep.getSheared()).thenReturn(true);
        Map<Object, Object> sheepDetails = details();
        VanillaEntityMetadata.addSheep(sheep, sheepDetails);
        assertEquals(3, ((Map<?, ?>) sheepDetails.get("sheep")).get("sheepColor"));

        EntityWitch witch = mock(EntityWitch.class);
        when(witch.getAggressive()).thenReturn(true);
        Map<Object, Object> witchDetails = details();
        VanillaEntityMetadata.addWitch(witch, witchDetails);
        assertEquals(true, ((Map<?, ?>) witchDetails.get("witch")).get("isAggressive"));

        EntityZombie zombie = mock(EntityZombie.class);
        when(zombie.isVillager()).thenReturn(true);
        when(zombie.isConverting()).thenReturn(true);
        Map<Object, Object> zombieDetails = details();
        VanillaEntityMetadata.addZombie(zombie, zombieDetails);
        assertEquals(true, ((Map<?, ?>) zombieDetails.get("zombie")).get("isVillagerZombie"));

        EntityWolf wolf = mock(EntityWolf.class);
        when(wolf.getWolfShaking()).thenReturn(true);
        when(wolf.isAngry()).thenReturn(true);
        when(wolf.getCollarColor()).thenReturn(7);
        Map<Object, Object> wolfDetails = details();
        VanillaEntityMetadata.addWolf(wolf, wolfDetails);
        assertEquals(7, ((Map<?, ?>) wolfDetails.get("wolf")).get("collarColor"));
    }

    @Test
    void readsHorseTameableAndVillagerMetadata() {
        EntityHorse horse = mock(EntityHorse.class);
        when(horse.isEatingHaystack()).thenReturn(true);
        when(horse.getHasReproduced()).thenReturn(true);
        when(horse.func_110205_ce()).thenReturn(true);
        when(horse.getHorseType()).thenReturn(1);
        when(horse.getHorseVariant()).thenReturn(2);
        when(horse.getTemper()).thenReturn(10);
        when(horse.isTame()).thenReturn(true);
        when(horse.func_152119_ch()).thenReturn("owner");
        when(horse.isChested()).thenReturn(false);
        Map<Object, Object> horseDetails = details();
        VanillaEntityMetadata.addHorse(horse, horseDetails);
        Map<?, ?> horseData = (Map<?, ?>) horseDetails.get("horse");
        assertEquals(1, horseData.get("horseType"));
        assertEquals("owner", horseData.get("ownerUUID"));
        assertNull(horseData.get("chest"));

        EntityTameable tameable = mock(EntityTameable.class);
        when(tameable.isTamed()).thenReturn(true);
        when(tameable.isSitting()).thenReturn(true);
        when(tameable.func_152113_b()).thenReturn("owner");
        Map<Object, Object> tameDetails = details();
        VanillaEntityMetadata.addTameable(tameable, tameDetails);
        assertEquals(true, ((Map<?, ?>) tameDetails.get("tameable")).get("isSitting"));

        EntityVillager villager = mock(EntityVillager.class);
        when(villager.getProfession()).thenReturn(2);
        when(villager.isMating()).thenReturn(true);
        when(villager.isPlaying()).thenReturn(false);
        when(villager.isTrading()).thenReturn(false);
        Map<Object, Object> villagerDetails = details();
        VanillaEntityMetadata.addVillager(villager, villagerDetails);
        assertEquals(2, ((Map<?, ?>) villagerDetails.get("villager")).get("profession"));
    }

    @Test
    void readsLivingMetadata() {
        EntityLivingBase living = mock(EntityLivingBase.class);
        DataWatcher watcher = mock(DataWatcher.class);
        when(watcher.getWatchableObjectFloat(anyInt())).thenReturn(5.0F);
        set(living, net.minecraft.entity.Entity.class, "dataWatcher", watcher);
        IAttributeInstance attribute = mock(IAttributeInstance.class);
        when(attribute.getAttributeValue()).thenReturn(5.0D);
        when(living.getEntityAttribute(any())).thenReturn(attribute);
        when(living.getActivePotionEffects()).thenReturn(Collections.emptyList());
        Map<Object, Object> details = details();
        VanillaEntityMetadata.addLiving(living, details);
        Map<?, ?> data = (Map<?, ?>) details.get("living");
        assertEquals(5.0F, data.get("health"));
        assertEquals(5.0F, data.get("maxHealth"));
        assertNotNull(data.get("armor"));
        assertNotNull(data.get("potionEffects"));
        assertTrue(data.get("potion_effects") instanceof List);
        assertNull(data.get("lookingAt"));
    }

    @Test
    void readsPlayerAndBossMetadata() {
        EntityPlayer player = mock(EntityPlayer.class);
        InventoryPlayer inventory = mock(InventoryPlayer.class);
        when(inventory.getSizeInventory()).thenReturn(1);
        when(inventory.getStackInSlot(0)).thenReturn(new ItemStack(new Item()));
        set(player, EntityPlayer.class, "inventory", inventory);
        FoodStats food = mock(FoodStats.class);
        when(food.getFoodLevel()).thenReturn(12);
        when(player.getFoodStats()).thenReturn(food);
        when(player.getGameProfile()).thenReturn(new com.mojang.authlib.GameProfile(null, "Tester"));
        player.capabilities = mock(PlayerCapabilities.class);
        player.experienceLevel = 4;
        player.experience = 0.5F;
        when(player.xpBarCap()).thenReturn(20);
        Map<Object, Object> playerDetails = details();
        VanillaEntityMetadata.addPlayer(player, playerDetails);
        Map<?, ?> data = (Map<?, ?>) playerDetails.get("player");
        assertEquals(12, data.get("foodLevel"));
        assertTrue(data.get("inventory") instanceof Map);
        assertEquals(4, ((Map<?, ?>) data.get("experience")).get("level"));

        IBossDisplayData boss = mock(IBossDisplayData.class);
        when(boss.func_145748_c_()).thenReturn(new ChatComponentText("Boss"));
        when(boss.getHealth()).thenReturn(100.0F);
        when(boss.getMaxHealth()).thenReturn(200.0F);
        Map<Object, Object> bossDetails = details();
        VanillaEntityMetadata.addBoss(boss, bossDetails);
        assertEquals("Boss", ((Map<?, ?>) bossDetails.get("boss")).get("name"));
    }

    @Test
    void inventoryPotionAndLookingHelpersAreDefensive() {
        IInventory inventory = mock(IInventory.class);
        when(inventory.getSizeInventory()).thenReturn(1);
        when(inventory.getStackInSlot(0)).thenReturn(new ItemStack(new Item()));
        Map<Object, Object> items = VanillaEntityMetadata.inventory(inventory);
        assertEquals(1, items.size());

        assertEquals(Collections.emptyList(), VanillaEntityMetadata.potionEffectList(null));
        PotionEffect effect = mock(PotionEffect.class);
        when(effect.getDuration()).thenReturn(40);
        when(effect.getAmplifier()).thenReturn(1);
        when(effect.getIsAmbient()).thenReturn(false);
        when(effect.getPotionID()).thenReturn(-1);
        List<Map<Object, Object>> effects = VanillaEntityMetadata.potionEffectList(Collections.singletonList(effect));
        assertEquals(1, effects.size());
        assertEquals(
            2,
            effects.get(0)
                .get("duration"));

        EntityLivingBase living = mock(EntityLivingBase.class);
        World world = mock(World.class);
        when(world.rayTraceBlocks(any(), any()))
            .thenReturn(new MovingObjectPosition(1, 2, 3, 1, Vec3.createVectorHelper(1, 2, 3)));
        when(living.getLook(anyFloat())).thenReturn(Vec3.createVectorHelper(0, 0, 1));
        when(living.getEyeHeight()).thenReturn(1.62F);
        set(living, net.minecraft.entity.Entity.class, "worldObj", world);
        Map<Object, Object> looking = VanillaEntityMetadata.lookingAt(living);
        assertEquals("block", looking.get("type"));
        assertEquals(1, ((Map<?, ?>) looking.get("position")).get("x"));
        assertNull(VanillaEntityMetadata.lookingAt(mock(EntityLivingBase.class)));
    }

    private static Map<Object, Object> details() {
        return new LinkedHashMap<>();
    }

    private static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
