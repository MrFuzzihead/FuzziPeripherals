package com.mrfuzzihead.fuzziperipherals.content.ticket;

import java.util.Collections;
import java.util.Set;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/** Railcraft routing-ticket machine peripheral. */
@Asynchronous
@PeripheralTypeId("ticket_machine")
@FeatureGroup("fuzziperipherals-ticket-machine")
public final class TicketMachineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTicketMachine.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ticket_machine";
    }

    @Override
    public Set<String> getAdditionalTypes() {
        return Collections.singleton("openperipheral_ticketmachine");
    }

    @ScriptCallable(
        name = "createTicket",
        description = "Create routing tickets from the machine's paper and black ink.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean createTicket(TileTicketMachine machine,
        @Arg(name = "destination", description = "Routing destination, 1-32 characters.") String destination,
        @Optionals @Arg(name = "amount", description = "Ticket count, 1-64; defaults to 1.") Integer amount)
        throws LuaException {
        try {
            return machine.createTicket(destination, amount == null ? 1 : amount);
        } catch (IllegalArgumentException e) {
            throw new LuaException(e.getMessage());
        }
    }

    @ScriptCallable(
        name = "getOwner",
        description = "Name of the player who placed this machine.",
        returnTypes = { ReturnType.STRING })
    public String getOwner(TileTicketMachine machine) {
        return machine.getOwnerName();
    }
}
