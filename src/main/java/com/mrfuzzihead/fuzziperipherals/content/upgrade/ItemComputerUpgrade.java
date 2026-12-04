package com.mrfuzzihead.fuzziperipherals.content.upgrade;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;

/**
 * CCTweaks-compatible computer upgrade item: sneak-use on a normal placed computer or turtle to convert it in place.
 *
 * <p>
 * The block is only replaced where the family is encoded in the block itself (turtles); computers flip the family
 * metadata bit and keep the same tile. That preserves the computer ID, label, on-state and running ServerComputer
 * identity without copying NBT through a temporary item.
 * </p>
 */
public class ItemComputerUpgrade extends Item {

    public ItemComputerUpgrade() {
        setUnlocalizedName("fuzziperipherals.computer_upgrade");
        setTextureName("fuzziperipherals:computer_upgrade");
        setMaxStackSize(16);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!Config.computerUpgradeEnabled) {
            return false;
        }
        if (world.isRemote) {
            // Let the block-use packet reach the server; the client must not open the computer GUI.
            return false;
        }
        if (!player.isSneaking()) {
            return false;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile == null) {
            return false;
        }

        boolean result;
        if (tile instanceof TileTurtle) {
            result = useTurtle(stack, player, (TileTurtle) tile);
        } else if (tile instanceof TileComputerBase) {
            result = useComputer(player, (TileComputerBase) tile);
        } else {
            result = false;
        }

        if (result && !player.capabilities.isCreativeMode) {
            if (--stack.stackSize <= 0) {
                player.destroyCurrentEquippedItem();
            }
        }
        return result;
    }

    private static boolean useComputer(EntityPlayer player, TileComputerBase tile) {
        int x = tile.xCoord;
        int y = tile.yCoord;
        int z = tile.zCoord;
        World world = tile.getWorldObj();
        Block block = tile.getBlock();

        if (block != ComputerCraft.Blocks.computer) {
            return false;
        }
        if (tile.getFamily() != ComputerFamily.Normal) {
            return false;
        }
        if (!ComputerCraft.isBlockEditable(world, x, y, z, player)) {
            return false;
        }

        boolean wasOn = tile.getComputer() != null && tile.getComputer()
            .isOn();
        String oldLabel = tile.getComputer() == null ? null
            : tile.getComputer()
                .getLabel();
        int metadata = world.getBlockMetadata(x, y, z);
        if ((metadata & 8) != 0) {
            return false;
        }

        if (!world.setBlockMetadataWithNotify(x, y, z, metadata | 8, 3)) {
            return false;
        }

        // The old ServerComputer was constructed as Normal; recreate it so the terminal becomes colour.
        tile.invalidate();
        tile.validate();
        ServerComputer computer = tile.createServerComputer();
        if (computer != null) {
            if (oldLabel != null) {
                computer.setLabel(oldLabel);
            }
            if (wasOn) {
                computer.turnOn();
            }
        }
        tile.updateBlock();
        return true;
    }

    private static boolean useTurtle(ItemStack stack, EntityPlayer player, TileTurtle tile) {
        int x = tile.xCoord;
        int y = tile.yCoord;
        int z = tile.zCoord;
        World world = tile.getWorldObj();
        Block block = tile.getBlock();

        if (block != ComputerCraft.Blocks.turtle && block != ComputerCraft.Blocks.turtleExpanded) {
            return false;
        }
        if (tile.getFamily() != ComputerFamily.Normal) {
            return false;
        }
        if (!ComputerCraft.isBlockEditable(world, x, y, z, player)) {
            return false;
        }

        boolean wasOn = tile.getComputer() != null && tile.getComputer()
            .isOn();
        String oldLabel = tile.getComputer() == null ? null
            : tile.getComputer()
                .getLabel();
        boolean paid = false;
        if (!player.capabilities.isCreativeMode) {
            if (countGold(player.inventory) < 7) {
                message(player, "7 gold required.");
                return false;
            }
            if (!takeGold(player.inventory, 7)) {
                message(player, "7 gold required.");
                return false;
            }
            paid = true;
            player.inventoryContainer.detectAndSendChanges();
        }

        boolean success = false;
        tile.setMoved(true);
        try {
            if (!world.setBlock(x, y, z, ComputerCraft.Blocks.turtleAdvanced)) {
                return false;
            }
            TileEntity newTile = world.getTileEntity(x, y, z);
            if (!(newTile instanceof TileTurtle) || newTile == tile) {
                return false;
            }

            TileTurtle newTurtle = (TileTurtle) newTile;
            newTurtle.transferStateFrom(tile);
            newTurtle.invalidate();
            newTurtle.validate();
            ServerComputer computer = newTurtle.createServerComputer();
            if (computer != null) {
                if (oldLabel != null) {
                    computer.setLabel(oldLabel);
                }
                if (wasOn) {
                    computer.turnOn();
                }
            }
            newTurtle.updateBlock();
            success = true;
            return true;
        } finally {
            if (!success) {
                tile.setMoved(false);
                if (paid) {
                    player.inventory.addItemStackToInventory(new ItemStack(Items.gold_ingot, 7));
                    player.inventoryContainer.detectAndSendChanges();
                }
            }
        }
    }

    private static int countGold(IInventory inventory) {
        int count = 0;
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() == Items.gold_ingot) {
                count += stack.stackSize;
            }
        }
        return count;
    }

    private static boolean takeGold(IInventory inventory, int amount) {
        int left = amount;
        for (int i = 0; i < inventory.getSizeInventory() && left > 0; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack == null || stack.getItem() != Items.gold_ingot) {
                continue;
            }
            int take = Math.min(left, stack.stackSize);
            stack.stackSize -= take;
            left -= take;
            if (stack.stackSize <= 0) {
                inventory.setInventorySlotContents(i, null);
            }
        }
        return left == 0;
    }

    private static void message(EntityPlayer player, String text) {
        player.addChatMessage(
            new ChatComponentText(text).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_RED)));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        list.add(StatCollector.translateToLocal("gui.tooltip.fuzziperipherals.computer_upgrade"));
    }
}
