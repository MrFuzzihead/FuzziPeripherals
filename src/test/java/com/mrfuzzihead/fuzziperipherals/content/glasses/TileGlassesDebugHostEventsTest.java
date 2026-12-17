package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

import dan200.computercraft.api.peripheral.IComputerAccess;

class TileGlassesDebugHostEventsTest {

    @Test
    void queuesAttachAndDetachEventsToAttachedComputers() {
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        long terminalId = host.getOrCreateTerminalId();
        IComputerAccess computer = mock(IComputerAccess.class);
        host.addComputer(computer);

        EntityPlayerMP player = mock(EntityPlayerMP.class);
        UUID uuid = UUID.randomUUID();
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getUniqueID()).thenReturn(uuid);

        host.onUserAttached(player);
        verify(computer).queueEvent(
            eq("glasses_attach"),
            aryEq(new Object[] { TerminalId.format(terminalId), "Alice", uuid.toString() }));

        host.onUserDetached(player);
        verify(computer).queueEvent(
            eq("glasses_detach"),
            aryEq(new Object[] { TerminalId.format(terminalId), "Alice", uuid.toString() }));

        host.removeComputer(computer);
        clearInvocations(computer);
        host.onUserAttached(player);
        verify(computer, never()).queueEvent(eq("glasses_attach"), org.mockito.ArgumentMatchers.any(Object[].class));
    }
}
