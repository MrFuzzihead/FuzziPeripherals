package com.mrfuzzihead.fuzziperipherals.content.tool;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Crafting item for the Gripping (meta 0) and Manipulative (meta 1) turtle upgrades. */
public class ItemToolHost extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon advanced;

    public ItemToolHost() {
        setUnlocalizedName("fuzziperipherals.tool_host");
        setTextureName("fuzziperipherals:tool_host");
        setHasSubtypes(true);
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(this, 1, 0));
        list.add(new ItemStack(this, 1, 1));
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return stack.getItemDamage() == 1 ? super.getUnlocalizedName() + ".advanced" : super.getUnlocalizedName();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon("fuzziperipherals:tool_host");
        advanced = register.registerIcon("fuzziperipherals:tool_host_advanced");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return metadata == 1 ? advanced : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        list.add(
            StatCollector.translateToLocal(
                stack.getItemDamage() == 1 ? "item.fuzziperipherals.tool_host.advanced.tooltip"
                    : "item.fuzziperipherals.tool_host.tooltip"));
    }
}
