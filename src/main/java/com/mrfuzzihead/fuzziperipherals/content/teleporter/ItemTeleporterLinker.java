package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

public class ItemTeleporterLinker extends Item {

    private static final String SOURCE_DIM = "sourceDim";
    private static final String SOURCE_X = "sourceX";
    private static final String SOURCE_Y = "sourceY";
    private static final String SOURCE_Z = "sourceZ";
    private static final String SOURCE_NAME = "sourceName";

    public ItemTeleporterLinker() {
        setUnlocalizedName("fuzziperipherals.teleporter_linker");
        setTextureName("fuzziperipherals:teleporter_linker");
        setMaxStackSize(1);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileTeleporter)) {
            return false;
        }
        return useOnTeleporter(stack, player, world, (TileTeleporter) tile, x, y, z);
    }

    boolean useOnTeleporter(ItemStack stack, EntityPlayer player, World world, TileTeleporter tile, int x, int y,
        int z) {
        if (player.isSneaking()) {
            clearSource(stack);
            message(player, TeleporterText.gray("Warp Linker: pending link cleared."));
            return true;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(SOURCE_DIM)) {
            if (tag == null) {
                tag = new NBTTagCompound();
                stack.setTagCompound(tag);
            }
            tag.setInteger(SOURCE_DIM, world.provider.dimensionId);
            tag.setInteger(SOURCE_X, x);
            tag.setInteger(SOURCE_Y, y);
            tag.setInteger(SOURCE_Z, z);
            tag.setString(SOURCE_NAME, world.provider.getDimensionName());
            message(
                player,
                TeleporterText.aqua("Warp Linker: source set to " + TeleporterText.location(world, x, y, z) + "."),
                TeleporterText.gray("Right-click the destination anchor, or sneak-right-click to cancel."));
            return true;
        }

        int sourceDim = tag.getInteger(SOURCE_DIM);
        int sourceX = tag.getInteger(SOURCE_X);
        int sourceY = tag.getInteger(SOURCE_Y);
        int sourceZ = tag.getInteger(SOURCE_Z);
        String sourceName = tag.hasKey(SOURCE_NAME) ? tag.getString(SOURCE_NAME) : null;
        if (sourceDim == world.provider.dimensionId && sourceX == x && sourceY == y && sourceZ == z) {
            clearSource(stack);
            message(player, TeleporterText.gray("Warp Linker: link cancelled."));
            return true;
        }
        MinecraftServer server = MinecraftServer.getServer();
        World sourceWorld = server == null ? null : server.worldServerForDimension(sourceDim);
        TileEntity sourceTile = sourceWorld == null ? null : sourceWorld.getTileEntity(sourceX, sourceY, sourceZ);
        if (!(sourceTile instanceof TileTeleporter)) {
            clearSource(stack);
            message(player, TeleporterText.red("Warp Linker: source teleporter no longer exists."));
            return true;
        }
        TileTeleporter source = (TileTeleporter) sourceTile;
        if (source.findLink(world.provider.dimensionId, x, y, z) != null) {
            clearSource(stack);
            message(player, TeleporterText.red("Warp Linker: those anchors are already linked."));
            return true;
        }
        if (source.isFull()) {
            message(
                player,
                TeleporterText.red("Warp Linker: source anchor is full (" + source.getMaxLinks() + " links)."));
            return true;
        }
        String name = "Link " + (source.getLinks()
            .size() + 1);
        if (!source.addLink(world.provider.dimensionId, x, y, z, name)) {
            message(player, TeleporterText.red("Warp Linker: link failed."));
            return true;
        }
        clearSource(stack);
        message(
            player,
            TeleporterText.aqua("Warp Linker: linked " + name + "."),
            TeleporterText.gray(
                TeleporterText.location(sourceDim, sourceName, sourceX, sourceY, sourceZ) + " -> "
                    + TeleporterText.location(world, x, y, z)));
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && player.isSneaking()) {
            clearSource(stack);
            message(player, TeleporterText.gray("Warp Linker: pending link cleared."));
        }
        return stack;
    }

    private static void clearSource(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        tag.removeTag(SOURCE_DIM);
        tag.removeTag(SOURCE_X);
        tag.removeTag(SOURCE_Y);
        tag.removeTag(SOURCE_Z);
        tag.removeTag(SOURCE_NAME);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(SOURCE_DIM)) {
            NBTTagCompound tag = stack.getTagCompound();
            String sourceName = tag.hasKey(SOURCE_NAME) ? tag.getString(SOURCE_NAME) : null;
            list.add(
                EnumChatFormatting.GRAY + "Source: "
                    + EnumChatFormatting.WHITE
                    + TeleporterText.location(
                        tag.getInteger(SOURCE_DIM),
                        sourceName,
                        tag.getInteger(SOURCE_X),
                        tag.getInteger(SOURCE_Y),
                        tag.getInteger(SOURCE_Z)));
            list.add(EnumChatFormatting.GRAY + "Right-click a destination anchor.");
            list.add(EnumChatFormatting.GRAY + "Sneak-right-click to cancel.");
        } else {
            list.add(EnumChatFormatting.GRAY + "Right-click a source anchor, then a destination anchor.");
            list.add(EnumChatFormatting.GRAY + "Sneak-right-click to cancel.");
        }
    }

    private static void message(EntityPlayer player, String... lines) {
        for (String line : lines) {
            player.addChatMessage(new ChatComponentText(line));
        }
    }
}
