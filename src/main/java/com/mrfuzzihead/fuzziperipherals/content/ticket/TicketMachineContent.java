package com.mrfuzzihead.fuzziperipherals.content.ticket;

import net.minecraft.block.Block;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.ItemBlockTooltip;

import cpw.mods.fml.common.registry.GameRegistry;

/** Registration for the Railcraft ticket machine, loaded only when Railcraft is present. */
public final class TicketMachineContent {

    public static final String NAME = "ticket_machine";

    public static Block ticketMachine;

    private TicketMachineContent() {}

    public static void register() {
        if (ticketMachine != null) {
            return;
        }
        ticketMachine = new BlockTicketMachine();
        GameRegistry.registerBlock(ticketMachine, ItemBlockTooltip.class, NAME);
        GameRegistry.registerTileEntity(TileTicketMachine.class, FuzziPeripherals.MODID + ":" + NAME);
    }
}
