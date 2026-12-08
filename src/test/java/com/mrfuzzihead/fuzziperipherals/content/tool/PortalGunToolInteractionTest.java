package com.mrfuzzihead.fuzziperipherals.content.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

import org.junit.jupiter.api.Test;

import portalgun.common.item.ItemPortalGun;

class PortalGunToolInteractionTest {

    @Test
    void recognisesPortalGunItems() {
        assertTrue(PortalGunToolInteraction.isPortalGun(new ItemStack(new ItemPortalGun())));
        assertFalse(PortalGunToolInteraction.isPortalGun(new ItemStack(new Item())));
        assertFalse(PortalGunToolInteraction.isPortalGun(null));
    }

    @Test
    void delegatesPortalNumberToShooter() {
        FakePlayer player = mock(FakePlayer.class);
        ItemStack gun = new ItemStack(new ItemPortalGun());
        AtomicInteger seen = new AtomicInteger();
        assertTrue(PortalGunToolInteraction.shootWith((who, stack, portal) -> {
            seen.set(portal);
            return true;
        }, player, gun, PortalGunToolInteraction.ORANGE));
        assertEquals(PortalGunToolInteraction.ORANGE, seen.get());

        assertFalse(
            PortalGunToolInteraction.shootWith(
                (who, stack, portal) -> true,
                player,
                new ItemStack(new Item()),
                PortalGunToolInteraction.BLUE));
    }
}
