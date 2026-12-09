package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.UUID;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TicketMachineContent;
import com.mrfuzzihead.fuzziperipherals.content.ticket.TileTicketMachine;

import dan200.computercraft.api.peripheral.IPeripheral;
import mods.railcraft.common.items.ItemTicket;

/** Real Railcraft ticket-machine registration, adapter and ticket-generation checks. */
final class TicketMachineChecks {

    private static final int X = 420;
    private static final int Y = 120;
    private static final int Z = 8;
    private static final UUID OWNER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private TicketMachineChecks() {}

    static void run(World world) {
        GameTestChecks.check("Ticket machine: module loaded", ModuleRegistry.isLoaded("ticket_machine"));
        GameTestChecks.check("Ticket machine: block registered", TicketMachineContent.ticketMachine != null);
        if (TicketMachineContent.ticketMachine == null) {
            return;
        }
        world.setBlock(X, Y, Z, TicketMachineContent.ticketMachine, 0, 3);
        TileTicketMachine tile = (TileTicketMachine) world.getTileEntity(X, Y, Z);
        GameTestChecks.check("Ticket machine: tile exists", tile != null);
        if (tile == null) {
            return;
        }
        tile.setOwner(new GameProfile(OWNER_ID, "TicketTester"));
        tile.setInventorySlotContents(TileTicketMachine.SLOT_PAPER, new ItemStack(Items.paper, 5));
        tile.setInventorySlotContents(TileTicketMachine.SLOT_INK, new ItemStack(Items.dye, 5, 0));

        IPeripheral peripheral = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks
            .check("Ticket machine: peripheral resolves", IntegrationTestSupport.hasType(peripheral, "ticket_machine"));
        GameTestChecks.check("Ticket machine: owner method", IntegrationTestSupport.hasMethod(peripheral, "getOwner"));
        GameTestChecks
            .check("Ticket machine: createTicket method", IntegrationTestSupport.hasMethod(peripheral, "createTicket"));

        Object[] owner = IntegrationTestSupport.call(peripheral, "getOwner");
        GameTestChecks
            .check("Ticket machine: owner value", owner != null && owner.length > 0 && "TicketTester".equals(owner[0]));
        Object[] created = IntegrationTestSupport.call(peripheral, "createTicket", "Test Destination", 5);
        GameTestChecks.check(
            "Ticket machine: createTicket succeeds",
            created != null && created.length > 0 && Boolean.TRUE.equals(created[0]));
        ItemStack output = tile.getStackInSlot(TileTicketMachine.SLOT_OUTPUT);
        GameTestChecks.check(
            "Ticket machine: ticket output exists",
            output != null && output.getItem() instanceof ItemTicket && output.stackSize == 5);
        GameTestChecks.check(
            "Ticket machine: ticket destination",
            output != null && "Test Destination".equals(ItemTicket.getDestination(output)));
    }
}
