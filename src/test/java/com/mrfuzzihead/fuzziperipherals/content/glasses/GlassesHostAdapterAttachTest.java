package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

class GlassesHostAdapterAttachTest {

    @AfterEach
    void clearAdapters() {
        AdapterRegistry.clear();
    }

    @Test
    void adapterAttachLetsHostQueueLifecycleEvents() {
        AdapterRegistry.register(new GlassesHostAdapter());
        TileGlassesDebugHost host = new TileGlassesDebugHost();
        long terminalId = host.getOrCreateTerminalId();
        IPeripheral peripheral = AdapterRegistry.modulesFor(host, 2)
            .get(0);
        IComputerAccess computer = mock(IComputerAccess.class);
        peripheral.attach(computer);

        EntityPlayerMP player = mock(EntityPlayerMP.class);
        UUID uuid = UUID.randomUUID();
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getUniqueID()).thenReturn(uuid);
        host.onUserAttached(player);

        verify(computer).queueEvent(
            eq("glasses_attach"),
            aryEq(new Object[] { TerminalId.format(terminalId), "Alice", uuid.toString() }));
    }
}
