package com.mrfuzzihead.fuzziperipherals.content;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * ItemBlock that renders a short block tooltip from {@code <block unlocalized name>.tooltip}.
 *
 * <p>
 * Registering this as the item class keeps the tooltip with the block item instead of requiring a
 * separate item registration. Future blocks should add the same lang key.
 * </p>
 */
public class ItemBlockTooltip extends ItemBlock {

    private final Block block;

    public ItemBlockTooltip(Block block) {
        super(block);
        this.block = block;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        list.add(StatCollector.translateToLocal(block.getUnlocalizedName() + ".tooltip"));
    }
}
