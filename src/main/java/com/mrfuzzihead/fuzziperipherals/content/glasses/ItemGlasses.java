package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ClientComputer;

/** Helmet-slot glasses item. The slot abstraction keeps the terminal key independent of the equipment slot. */
public class ItemGlasses extends ItemArmor {

    public ItemGlasses() {
        super(ArmorMaterial.CLOTH, 0, 0);
        setUnlocalizedName("fuzziperipherals.glasses");
        setTextureName("fuzziperipherals:glasses");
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

    public int getBoundComputerId(ItemStack stack) {
        return ComputerBinding.getComputerId(stack);
    }

    /**
     * Bind to a fixed Computer. A missing terminal id is created alongside the binding. If the existing terminal id
     * belongs to a debug host, the binding gets a fresh terminal id so one terminal has one explicit owner.
     */
    public void bindToComputer(ItemStack stack, int computerId) {
        if (stack != null) {
            long existing = TerminalId.get(stack);
            if (existing > 0L && GlassesHostRegistry.get(existing) instanceof TileGlassesDebugHost) {
                TerminalId.set(stack, TerminalId.random());
            }
        }
        ComputerBinding.bind(stack, computerId);
    }

    /** Bind to a debug host terminal and clear any fixed-Computer binding so the two cannot coexist. */
    public void bindToDebugHost(ItemStack stack, long terminalId) {
        ComputerBinding.clear(stack);
        TerminalId.set(stack, terminalId);
    }

    /** Remove the fixed-Computer binding; the terminal identity survives. */
    public void clearComputerBinding(ItemStack stack) {
        ComputerBinding.clear(stack);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(net.minecraft.entity.EntityLivingBase entityLiving,
        ItemStack itemStack, int armorSlot) {
        return armorSlot == 0 ? com.mrfuzzihead.fuzziperipherals.client.glasses.ModelGlasses.get() : null;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "fuzziperipherals:textures/models/glasses.png";
    }

    /** Use the ComputerCraft label when the client knows it, otherwise fall back to the numeric id. */
    static String boundComputerName(int computerId) {
        String label = null;
        try {
            if (ComputerCraft.clientComputerRegistry != null) {
                ClientComputer computer = ComputerCraft.clientComputerRegistry.lookup(computerId);
                if (computer != null) {
                    label = computer.getLabel();
                }
            }
        } catch (RuntimeException ignored) {
            // A client that has not received computer state yet uses the stable numeric fallback.
        }
        if (label != null && !label.trim()
            .isEmpty()) {
            return label.trim();
        }
        return "Computer " + computerId;
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("item.fuzziperipherals.glasses.tooltip"));
        String bindingColor = EnumChatFormatting.AQUA.toString();
        int computerId = ComputerBinding.getComputerId(stack);
        if (computerId > 0) {
            tooltip.add(bindingColor + "Bound to " + boundComputerName(computerId));
        } else {
            tooltip.add(bindingColor + "Not bound to a computer");
        }
        long terminalId = TerminalId.get(stack);
        if (terminalId > 0L) {
            tooltip.add(bindingColor + "Terminal: " + TerminalId.format(terminalId));
        }
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }

    /**
     * Right-click a Computer or Turtle to bind this item to its computer id.
     *
     * <p>
     * An unbound item binds. An item already bound to a different computer changes its binding only while the
     * player is sneaking, which keeps an accidental right-click from stealing a terminal. Rebinding the same
     * computer is a no-op. Invalid computer ids are rejected with a message and never stored. Right-clicking
     * never clears an existing binding; use {@link #clearComputerBinding(ItemStack)} for that.
     * </p>
     */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world == null || world.isRemote || stack == null || player == null) {
            return false;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileComputerBase)) {
            return false;
        }
        int computerId = ComputerIds.resolve((TileComputerBase) tile);
        if (computerId <= 0) {
            player.addChatMessage(new ChatComponentText("That Computer or Turtle is not ready to bind yet."));
            return true;
        }
        int existing = ComputerBinding.getComputerId(stack);
        if (existing == computerId) {
            player.addChatMessage(new ChatComponentText("These glasses are already bound to Computer " + computerId));
            return true;
        }
        if (existing > 0 && !player.isSneaking()) {
            player.addChatMessage(
                new ChatComponentText(
                    "These glasses are bound to Computer " + existing
                        + ". Sneak-right-click to replace that binding."));
            return true;
        }
        bindToComputer(stack, computerId);
        long terminalId = TerminalId.get(stack);
        player.addChatMessage(
            new ChatComponentText(
                "Glasses bound to Computer " + computerId + " (terminal " + TerminalId.format(terminalId) + ")"));
        return true;
    }
}
