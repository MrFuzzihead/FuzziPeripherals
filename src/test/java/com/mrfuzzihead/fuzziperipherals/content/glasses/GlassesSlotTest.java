package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

class GlassesSlotTest {

    @AfterEach
    void restoreActiveSlot() {
        GlassesSlots.setActive(null);
    }

    @Test
    void readsTerminalFromHelmetSlot() {
        EntityPlayer player = player();
        InventoryPlayer inventory = player.inventory;
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        TerminalId.set(stack, 12345L);
        inventory.armorInventory[3] = stack;

        assertSame(stack, GlassesSlots.worn(player));
        assertEquals(12345L, GlassesSlots.terminalId(player));
        assertEquals(
            "helmet",
            GlassesSlots.active()
                .getName());
    }

    @Test
    void helmetSlotGetsAndSetsTheArmorStack() {
        EntityPlayer player = player();
        ItemStack stack = new ItemStack(new ItemGlasses());
        HelmetGlassesSlot slot = HelmetGlassesSlot.INSTANCE;

        assertNull(slot.get(player));
        slot.set(player, stack);
        assertSame(stack, slot.get(player));
        assertSame(stack, player.inventory.armorInventory[3]);

        slot.set(player, null);
        assertNull(slot.get(player));
        assertEquals("helmet", slot.getName());
    }

    @Test
    void helmetSlotToleratesMissingPlayerOrInventory() {
        HelmetGlassesSlot slot = HelmetGlassesSlot.INSTANCE;
        assertNull(slot.get(null));
        slot.set(null, new ItemStack(new ItemGlasses()));

        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = null;
        assertNull(slot.get(player));
        slot.set(player, new ItemStack(new ItemGlasses()));
    }

    @Test
    void wornIgnoresNonGlassesItems() {
        EntityPlayer player = player();
        player.inventory.armorInventory[3] = new ItemStack(Blocks.stone);

        assertNull(GlassesSlots.worn(player));
        assertEquals(0L, GlassesSlots.terminalId(player));
        assertFalse(GlassesSlots.isWearing(player));
    }

    @Test
    void glassesWithoutTerminalNbtReportZero() {
        EntityPlayer player = player();
        player.inventory.armorInventory[3] = new ItemStack(new ItemGlasses());

        assertTrue(GlassesSlots.isWearing(player));
        assertEquals(0L, GlassesSlots.terminalId(player));
    }

    @Test
    void activeSlotSwitchingUsesTheCustomSlotAndRestoresTheHelmetDefault() {
        EntityPlayer player = player();
        ItemStack helmetStack = new ItemStack(new ItemGlasses());
        TerminalId.set(helmetStack, 1L);
        player.inventory.armorInventory[3] = helmetStack;

        assertSame(helmetStack, GlassesSlots.worn(player));

        ItemStack customStack = new ItemStack(new ItemGlasses());
        TerminalId.set(customStack, 2L);
        GlassesSlot custom = new GlassesSlot() {

            @Override
            public ItemStack get(EntityPlayer target) {
                return customStack;
            }

            @Override
            public void set(EntityPlayer target, ItemStack stack) {}

            @Override
            public String getName() {
                return "custom";
            }
        };

        GlassesSlots.setActive(custom);
        assertSame(custom, GlassesSlots.active());
        assertSame(customStack, GlassesSlots.worn(player));
        assertEquals(2L, GlassesSlots.terminalId(player));

        GlassesSlots.setActive(null);
        assertSame(HelmetGlassesSlot.INSTANCE, GlassesSlots.active());
        assertSame(helmetStack, GlassesSlots.worn(player));
        assertEquals(1L, GlassesSlots.terminalId(player));
    }

    @Test
    void wornAndTerminalIdTolerateNullPlayer() {
        assertNull(GlassesSlots.worn(null));
        assertEquals(0L, GlassesSlots.terminalId(null));
        assertFalse(GlassesSlots.isWearing(null));
    }

    private static EntityPlayer player() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(player);
        return player;
    }
}
