package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.client.glasses.GuiGlassesCapture;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** OPA-shaped wireless keyboard: opens the glasses capture screen. */
public class ItemWirelessKeyboard extends Item {

    public ItemWirelessKeyboard() {
        setUnlocalizedName("fuzziperipherals.wireless_keyboard");
        setTextureName("fuzziperipherals:wireless_keyboard");
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            long terminalId = GlassesSlots.terminalId(player);
            if (terminalId > 0L) {
                Minecraft.getMinecraft()
                    .displayGuiScreen(new GuiGlassesCapture(terminalId));
            }
        }
        return stack;
    }
}
