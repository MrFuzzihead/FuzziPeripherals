package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.potion.Potion;
import net.minecraftforge.client.event.RenderPlayerEvent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.BaublesGlassesCompat;

class BaublesGlassesRendererTest {

    private final BaublesGlassesRenderer renderer = new BaublesGlassesRenderer();

    @AfterEach
    void clearCompatCache() {
        BaublesGlassesCompat.resetForTest();
    }

    @Test
    void ignoresNullEventsAndNonHelmetArmorPasses() {
        renderer.onSetArmorModel(null);
        EntityPlayer player = player();
        renderer.onSetArmorModel(event(player, 0));
        renderer.onSetArmorModel(event(player, 1));
        renderer.onSetArmorModel(event(player, 2));
        renderer.onSetArmorModel(event(player, 4));
    }

    @Test
    void ignoresHelmetPassForNullPlayerOrInvisiblePlayer() {
        renderer.onSetArmorModel(event(null, 3));

        EntityPlayer player = player();
        when(player.isPotionActive(Potion.invisibility)).thenReturn(true);
        renderer.onSetArmorModel(event(player, 3));
    }

    @Test
    void ignoredHelmetPassWithoutBaublesGlassesDoesNotEnterRendering() {
        EntityPlayer player = player();
        when(player.isPotionActive(Potion.invisibility)).thenReturn(false);
        renderer.onSetArmorModel(event(player, 3));
    }

    private static EntityPlayer player() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(player);
        return player;
    }

    private static RenderPlayerEvent.SetArmorModel event(EntityPlayer player, int slot) {
        return new RenderPlayerEvent.SetArmorModel(player, null, slot, 0.5F, null);
    }
}
