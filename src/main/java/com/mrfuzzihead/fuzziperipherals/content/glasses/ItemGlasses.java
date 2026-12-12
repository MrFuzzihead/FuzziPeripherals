package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/** Helmet-slot glasses item. The slot abstraction keeps the terminal key independent of the equipment slot. */
public class ItemGlasses extends ItemArmor {

    public ItemGlasses() {
        super(ArmorMaterial.CLOTH, 0, 0);
        setUnlocalizedName("fuzziperipherals.glasses");
        setTextureName("minecraft:leather_helmet");
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    public long getTerminalId(ItemStack stack) {
        return TerminalId.get(stack);
    }

    public void setTerminalId(ItemStack stack, long terminalId) {
        TerminalId.set(stack, terminalId);
    }

    public void clearTerminalId(ItemStack stack) {
        TerminalId.clear(stack);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "minecraft:textures/models/armor/leather_layer_1.png";
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }
}
