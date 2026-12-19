package com.mrfuzzihead.fuzziperipherals.client.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerNeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dan200.computercraft.client.gui.GuiComputer;
import dan200.computercraft.shared.computer.core.ClientComputer;
import dan200.computercraft.shared.computer.core.ComputerFamily;

/** Full-screen 39x13 Advanced neural terminal GUI shown for the live server-supplied instance id. */
@SideOnly(Side.CLIENT)
public final class GuiNeuralComputer extends GuiComputer {

    public GuiNeuralComputer(EntityPlayer player, int instanceId) {
        this(new ContainerNeuralComputer(player, instanceId), NeuralTerminalClient.resolveComputer(instanceId));
    }

    public GuiNeuralComputer(Container container, int instanceId) {
        this(container, NeuralTerminalClient.resolveComputer(instanceId));
    }

    private GuiNeuralComputer(Container container, ClientComputer computer) {
        super(
            container,
            ComputerFamily.Advanced,
            computer,
            NeuralComputer.TERMINAL_WIDTH,
            NeuralComputer.TERMINAL_HEIGHT);
    }
}
