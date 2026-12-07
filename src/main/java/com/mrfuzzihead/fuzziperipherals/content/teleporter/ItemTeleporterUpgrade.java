package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

public class ItemTeleporterUpgrade extends Item {

    public ItemTeleporterUpgrade() {
        setUnlocalizedName("fuzziperipherals.teleporter_upgrade");
        setTextureName("fuzziperipherals:teleporter_upgrade");
        setMaxStackSize(16);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        if (!(world.getTileEntity(x, y, z) instanceof TileTeleporter)) {
            return false;
        }
        return useOnTeleporter(stack, player, world, (TileTeleporter) world.getTileEntity(x, y, z));
    }

    boolean useOnTeleporter(ItemStack stack, EntityPlayer player, World world, TileTeleporter tile) {
        if (!tile.upgrade()) {
            player.addChatMessage(new ChatComponentText(EnumChatFormatting.GRAY + "Teleporter is already upgraded"));
            return true;
        }
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize--;
        }
        player.addChatMessage(
            new ChatComponentText(EnumChatFormatting.AQUA + "Teleporter upgraded to " + tile.getMaxLinks() + " links"));
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        list.add(EnumChatFormatting.GRAY + "Use on a Teleporter Anchor.");
        list.add(EnumChatFormatting.GRAY + "Raises link capacity from 1 to 8.");
    }
}
