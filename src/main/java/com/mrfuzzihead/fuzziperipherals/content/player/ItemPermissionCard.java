package com.mrfuzzihead.fuzziperipherals.content.player;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.mojang.authlib.GameProfile;

public class ItemPermissionCard extends Item {

    public static final String TAG_PROFILE = "profile";
    public static final String TAG_GET_STACKS = "getStacks";
    public static final String TAG_WITHDRAW = "withdraw";
    public static final String TAG_DEPOSIT = "deposit";

    public ItemPermissionCard() {
        setUnlocalizedName("fuzziperipherals.permission_card");
        setTextureName("fuzziperipherals:permission_card");
        setMaxStackSize(1);
        setCreativeTab(com.mrfuzzihead.fuzziperipherals.content.ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            return stack;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(TAG_PROFILE)) {
            tag = stack.hasTagCompound() ? tag : new NBTTagCompound();
            NBTTagCompound profile = new NBTTagCompound();
            NBTUtil.func_152460_a(profile, player.getGameProfile());
            tag.setTag(TAG_PROFILE, profile);
            tag.setBoolean(TAG_GET_STACKS, false);
            tag.setBoolean(TAG_WITHDRAW, false);
            tag.setBoolean(TAG_DEPOSIT, false);
            stack.setTagCompound(tag);
            message(player, "Permission card bound to " + player.getCommandSenderName() + ". " + permissions(stack));
            return stack;
        }
        if (!isOwner(stack, player)) {
            message(player, "This permission card belongs to another player");
            return stack;
        }
        if (player.isSneaking()) {
            int mode = (flag(stack, TAG_GET_STACKS) ? 1 : 0) | (flag(stack, TAG_WITHDRAW) ? 2 : 0)
                | (flag(stack, TAG_DEPOSIT) ? 4 : 0);
            if (mode == 0) {
                mode = 1;
            } else if (mode == 1) {
                mode = 3;
            } else if (mode == 3) {
                mode = 5;
            } else if (mode == 5) {
                mode = 7;
            } else {
                mode = 0;
            }
            tag.setBoolean(TAG_GET_STACKS, (mode & 1) != 0);
            tag.setBoolean(TAG_WITHDRAW, (mode & 2) != 0);
            tag.setBoolean(TAG_DEPOSIT, (mode & 4) != 0);
            message(player, "Permissions: " + permissions(stack));
        } else {
            message(player, "Sneak-right-click to cycle permissions");
        }
        return stack;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(TAG_PROFILE)) {
            GameProfile profile = NBTUtil.func_152459_a(
                stack.getTagCompound()
                    .getCompoundTag(TAG_PROFILE));
            list.add("Player: " + (profile == null ? "?" : profile.getName()));
            list.add(permissionSummary(stack));
        } else {
            list.add(StatCollector.translateToLocal("item.fuzziperipherals.permission_card.tooltip"));
        }
    }

    public static boolean isOwner(ItemStack card, EntityPlayer player) {
        if (player == null || card == null
            || !card.hasTagCompound()
            || !card.getTagCompound()
                .hasKey(TAG_PROFILE)) {
            return false;
        }
        GameProfile profile = NBTUtil.func_152459_a(
            card.getTagCompound()
                .getCompoundTag(TAG_PROFILE));
        GameProfile playerProfile = player.getGameProfile();
        return profile != null && profile.getId() != null
            && playerProfile != null
            && playerProfile.getId() != null
            && profile.getId()
                .equals(playerProfile.getId());
    }

    public static boolean flag(ItemStack card, String key) {
        return card != null && card.hasTagCompound()
            && card.getTagCompound()
                .getBoolean(key);
    }

    public static String permissions(ItemStack card) {
        return "read=" + flag(card, TAG_GET_STACKS)
            + " withdraw="
            + flag(card, TAG_WITHDRAW)
            + " deposit="
            + flag(card, TAG_DEPOSIT);
    }

    public static String permissionSummary(ItemStack card) {
        StringBuilder summary = new StringBuilder();
        appendPermission(summary, card, TAG_GET_STACKS, "Read");
        appendPermission(summary, card, TAG_WITHDRAW, "Withdraw");
        appendPermission(summary, card, TAG_DEPOSIT, "Deposit");
        return summary.length() == 0 ? "No permissions" : summary.toString();
    }

    private static void appendPermission(StringBuilder summary, ItemStack card, String key, String label) {
        if (!flag(card, key)) {
            return;
        }
        if (summary.length() > 0) {
            summary.append(", ");
        }
        summary.append(label);
    }

    private static void message(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(EnumChatFormatting.GRAY + text));
    }
}
