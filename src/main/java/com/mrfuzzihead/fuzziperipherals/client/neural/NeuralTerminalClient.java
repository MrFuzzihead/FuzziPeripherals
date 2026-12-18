package com.mrfuzzihead.fuzziperipherals.client.neural;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ClientComputer;
import dan200.computercraft.shared.computer.core.ClientComputerRegistry;

/** Client-side resolution of the server-supplied live neural computer instance id. */
@SideOnly(Side.CLIENT)
public final class NeuralTerminalClient {

    private NeuralTerminalClient() {}

    public static ClientComputer resolveComputer(int instanceId) {
        if (instanceId < 0) {
            return null;
        }
        ClientComputerRegistry registry = ComputerCraft.clientComputerRegistry;
        if (registry == null) {
            return null;
        }
        ClientComputer existing = registry.get(instanceId);
        if (existing != null) {
            return existing;
        }
        ClientComputer created = new ClientComputer(instanceId);
        try {
            registry.add(instanceId, created);
        } catch (RuntimeException ignored) {
            // The client registry stores the computer before requesting state; tests may have no network channel.
        }
        ClientComputer added = registry.get(instanceId);
        return added == null ? created : added;
    }
}
