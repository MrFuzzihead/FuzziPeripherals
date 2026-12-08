package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import thaumcraft.api.IGoggles;
import thaumcraft.api.IRunicArmor;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.wands.IWandFocus;
import thaumcraft.common.entities.golems.EntityGolemBase;
import thaumcraft.common.entities.golems.EnumGolemType;

class ThaumcraftMetadataTest {

    private static final class TestMetadataItem extends Item
        implements IEssentiaContainerItem, IWandFocus, IRunicArmor, IGoggles {

        @Override
        public AspectList getAspects(ItemStack stack) {
            return new AspectList().add(Aspect.AIR, 3);
        }

        @Override
        public void setAspects(ItemStack stack, AspectList aspects) {}

        @Override
        public int getFocusColor() {
            return 0x123456;
        }

        @Override
        public IIcon getFocusDepthLayerIcon() {
            return null;
        }

        @Override
        public IIcon getOrnament() {
            return null;
        }

        @Override
        public WandFocusAnimation getAnimation() {
            return null;
        }

        @Override
        public AspectList getVisCost() {
            return new AspectList().add(Aspect.FIRE, 2);
        }

        @Override
        public boolean isVisCostPerTick() {
            return true;
        }

        @Override
        public ItemStack onFocusRightClick(ItemStack stack, World world, EntityPlayer player,
            MovingObjectPosition target) {
            return stack;
        }

        @Override
        public void onUsingFocusTick(ItemStack stack, EntityPlayer player, int count) {}

        @Override
        public void onPlayerStoppedUsingFocus(ItemStack stack, World world, EntityPlayer player, int count) {}

        @Override
        public String getSortingHelper(ItemStack stack) {
            return "";
        }

        @Override
        public boolean onFocusBlockStartBreak(ItemStack stack, int x, int y, int z, EntityPlayer player) {
            return false;
        }

        @Override
        public boolean acceptsEnchant(int enchant) {
            return false;
        }

        @Override
        public int getRunicCharge(ItemStack stack) {
            return 8;
        }

        @Override
        public boolean showIngamePopups(ItemStack stack, EntityLivingBase entity) {
            return true;
        }
    }

    @Test
    void itemMetadataAddsEssentiaFocusRunicAndGoggles() {
        Item item = new TestMetadataItem();
        ItemStack stack = new ItemStack(item);

        Map<Object, Object> details = new LinkedHashMap<>();
        new ThaumcraftItemMetadata().addDetails(stack, details);

        assertTrue(details.get("essentia_container") instanceof java.util.List, details.toString());
        @SuppressWarnings("unchecked")
        Map<Object, Object> focusData = (Map<Object, Object>) details.get("wand_focus");
        assertEquals(Boolean.TRUE, focusData.get("isPerTick"));
        assertEquals(0x123456, focusData.get("color"));
        @SuppressWarnings("unchecked")
        Map<Object, Object> runicData = (Map<Object, Object>) details.get("runic");
        assertEquals(8, runicData.get("charge"));
        assertEquals(Boolean.TRUE, details.get("goggles"));
    }

    @Test
    void golemMetadataAddsTypeOwnerAndCarryState() {
        EntityGolemBase golem = mock(EntityGolemBase.class);
        golem.golemType = EnumGolemType.WOOD;
        golem.advanced = true;
        golem.paused = false;
        golem.inactive = false;
        golem.upgrades = new byte[] { 1, 2 };
        golem.colors = new byte[] { 3, 4 };
        when(golem.getOwnerName()).thenReturn("Owner");
        when(golem.getCarryLimit()).thenReturn(8);
        when(golem.getFluidCarryLimit()).thenReturn(4);
        when(golem.getCarried()).thenReturn(new ItemStack(new Item()));

        Map<Object, Object> details = new LinkedHashMap<>();
        new ThaumcraftGolemMetadata().addDetails(golem, details);

        @SuppressWarnings("unchecked")
        Map<Object, Object> data = (Map<Object, Object>) details.get("golem");
        assertEquals("WOOD", data.get("type"));
        assertEquals(Boolean.TRUE, data.get("advanced"));
        assertEquals("Owner", data.get("owner"));
        assertEquals(8, data.get("carryLimit"));
        assertEquals(2, ((java.util.List<?>) data.get("upgrades")).size());
        assertEquals(2, ((java.util.List<?>) data.get("colors")).size());
    }
}
