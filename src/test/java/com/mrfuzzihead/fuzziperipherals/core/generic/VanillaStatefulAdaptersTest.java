package com.mrfuzzihead.fuzziperipherals.core.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import net.minecraft.block.BlockJukebox;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.tileentity.TileEntitySkull;

import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

class VanillaStatefulAdaptersTest {

    @Test
    void readsSpawnerEntityName() {
        TileEntityMobSpawner spawner = new TileEntityMobSpawner();
        spawner.func_145881_a()
            .setEntityName("Zombie");
        assertEquals("Zombie", new MobSpawnerAdapter().getSpawningMobName(spawner));
    }

    @Test
    void readsJukeboxRecord() {
        BlockJukebox.TileEntityJukebox jukebox = new BlockJukebox.TileEntityJukebox();
        JukeboxAdapter adapter = new JukeboxAdapter();
        assertFalse(adapter.hasRecord(jukebox));
        assertNull(adapter.getRecord(jukebox));
        jukebox.func_145857_a(new ItemStack(Items.record_13));
        assertTrue(adapter.hasRecord(jukebox));
        assertEquals(
            Items.record_13,
            adapter.getRecord(jukebox)
                .getItem());
    }

    @Test
    void readsSkullTypeAndPlayer() {
        TileEntitySkull skull = new TileEntitySkull();
        SkullAdapter adapter = new SkullAdapter();
        skull.func_152107_a(1);
        assertEquals(1, adapter.getType(skull));
        assertNull(adapter.getPlayer(skull));
        try {
            java.lang.reflect.Field profile = TileEntitySkull.class.getDeclaredField("field_152110_j");
            profile.setAccessible(true);
            profile.set(skull, new GameProfile(UUID.randomUUID(), "Alice"));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        assertEquals("Alice", adapter.getPlayer(skull));
    }

    @Test
    void readsFlowerPotContents() {
        Item flower = new Item();
        TileEntityFlowerPot pot = new TileEntityFlowerPot(flower, 2);
        FlowerPotAdapter adapter = new FlowerPotAdapter();
        ItemStack contents = adapter.getContents(pot);
        assertEquals(flower, contents.getItem());
        assertEquals(2, contents.getItemDamage());
        assertNull(adapter.getContents(new TileEntityFlowerPot()));
    }
}
