package com.mrfuzzihead.fuzziperipherals.client.neural;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ClientComputer;
import dan200.computercraft.shared.computer.core.ClientComputerRegistry;

class NeuralTerminalClientTest {

    private ClientComputerRegistry previousRegistry;

    @AfterEach
    void restore() {
        ComputerCraft.clientComputerRegistry = previousRegistry;
    }

    @Test
    void returnsExistingClientComputerWithoutAdding() {
        previousRegistry = ComputerCraft.clientComputerRegistry;
        ClientComputerRegistry registry = mock(ClientComputerRegistry.class);
        ClientComputer existing = mock(ClientComputer.class);
        when(registry.get(7)).thenReturn(existing);
        ComputerCraft.clientComputerRegistry = registry;

        assertSame(existing, NeuralTerminalClient.resolveComputer(7));
        verify(registry, never()).add(anyInt(), any(ClientComputer.class));
    }

    @Test
    void createsAndAddsMissingClientComputerByInstanceId() {
        previousRegistry = ComputerCraft.clientComputerRegistry;
        ClientComputerRegistry registry = mock(ClientComputerRegistry.class);
        when(registry.get(8)).thenReturn(null);
        ComputerCraft.clientComputerRegistry = registry;

        ClientComputer resolved = NeuralTerminalClient.resolveComputer(8);
        assertNotNull(resolved);
        verify(registry).add(eq(8), any(ClientComputer.class));
    }

    @Test
    void rejectsNegativeOrUnavailableRegistry() {
        previousRegistry = ComputerCraft.clientComputerRegistry;
        ComputerCraft.clientComputerRegistry = mock(ClientComputerRegistry.class);
        assertNull(NeuralTerminalClient.resolveComputer(-1));
        ComputerCraft.clientComputerRegistry = null;
        assertNull(NeuralTerminalClient.resolveComputer(7));
    }
}
