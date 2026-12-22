package com.mrfuzzihead.fuzziperipherals.core.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.client.neural.GuiNeuralComputer;
import com.mrfuzzihead.fuzziperipherals.client.neural.GuiNeuralLinks;
import com.mrfuzzihead.fuzziperipherals.client.neural.GuiNeuralModuleBay;
import com.mrfuzzihead.fuzziperipherals.client.neural.GuiPeripheralBayItem;
import com.mrfuzzihead.fuzziperipherals.client.player.GuiPlayerInterface;
import com.mrfuzzihead.fuzziperipherals.client.rack.GuiPeripheralRack;
import com.mrfuzzihead.fuzziperipherals.client.selector.GuiItemSelector;
import com.mrfuzzihead.fuzziperipherals.client.ticket.GuiTicketMachine;
import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerMobNeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerNeuralLinks;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralMobTerminalService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleBayService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralTerminalService;
import com.mrfuzzihead.fuzziperipherals.content.neural.PeripheralBayItemService;
import com.mrfuzzihead.fuzziperipherals.content.player.ContainerPlayerInterface;
import com.mrfuzzihead.fuzziperipherals.content.player.PlayerInterfaceTile;
import com.mrfuzzihead.fuzziperipherals.content.rack.ContainerPeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.rack.TilePeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.selector.ContainerItemSelector;
import com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector;
import com.mrfuzzihead.fuzziperipherals.content.ticket.ContainerTicketMachine;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TileTicketMachine;

import cpw.mods.fml.common.network.IGuiHandler;

/**
 * Single GUI dispatcher for this mod.
 *
 * <p>
 * FML stores one GUI handler per mod container. Registering one handler from each content module
 * silently replaced the earlier handlers, so only the last-registered GUI (the peripheral rack)
 * worked. This dispatcher chooses by tile type instead.
 * </p>
 */
public final class FuzziGuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == NeuralTerminalService.GUI_ID) {
            return NeuralTerminalService.createServerContainer(player, x);
        }
        if (id == NeuralModuleBayService.GUI_ID) {
            return NeuralModuleBayService.createServerContainer(player, x);
        }
        if (id == PeripheralBayItemService.GUI_ID) {
            return PeripheralBayItemService.createServerContainer(player, x);
        }
        if (id == NeuralMobTerminalService.GUI_ID) {
            return NeuralMobTerminalService.createServerContainer(player, x, y, z);
        }
        if (id == NeuralLinkService.GUI_ID) {
            return NeuralLinkService.createServerContainer(player, x, y, z);
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileTicketMachine) {
            return new ContainerTicketMachine(player.inventory, (TileTicketMachine) tile);
        }
        if (tile instanceof TilePeripheralRack) {
            return new ContainerPeripheralRack(player.inventory, (TilePeripheralRack) tile);
        }
        if (tile instanceof PlayerInterfaceTile) {
            return new ContainerPlayerInterface(player, (PlayerInterfaceTile) tile);
        }
        if (tile instanceof TileItemSelector) {
            return new ContainerItemSelector(player.inventory, (TileItemSelector) tile);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == NeuralTerminalService.GUI_ID) {
            return NeuralTerminalService.isTerminalEnabled() && x >= 0 ? new GuiNeuralComputer(player, x) : null;
        }
        if (id == NeuralModuleBayService.GUI_ID) {
            net.minecraft.item.ItemStack target = NeuralModuleBayService.resolveClientStack(player, x);
            return target == null ? null : new GuiNeuralModuleBay(player, target);
        }
        if (id == PeripheralBayItemService.GUI_ID) {
            net.minecraft.item.ItemStack target = PeripheralBayItemService.resolveClientStack(player, x);
            return target == null ? null : new GuiPeripheralBayItem(player, target);
        }
        if (id == NeuralMobTerminalService.GUI_ID) {
            return x >= 0 ? new GuiNeuralComputer(new ContainerMobNeuralComputer(player, x, y, z), x) : null;
        }
        if (id == NeuralLinkService.GUI_ID) {
            return NeuralLinkService.isEnabled() ? new GuiNeuralLinks(player, new ContainerNeuralLinks(player)) : null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileTicketMachine) {
            return new GuiTicketMachine(player, (TileTicketMachine) tile);
        }
        if (tile instanceof TilePeripheralRack) {
            return new GuiPeripheralRack(player, (TilePeripheralRack) tile);
        }
        if (tile instanceof PlayerInterfaceTile) {
            return new GuiPlayerInterface(player, (PlayerInterfaceTile) tile);
        }
        if (tile instanceof TileItemSelector) {
            return new GuiItemSelector(new ContainerItemSelector(player.inventory, (TileItemSelector) tile));
        }
        return null;
    }
}
