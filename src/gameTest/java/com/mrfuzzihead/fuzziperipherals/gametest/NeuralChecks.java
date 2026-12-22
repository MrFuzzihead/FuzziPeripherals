package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Collections;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerNeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemBaublesNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHosts;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralTerminalService;
import com.mrfuzzihead.fuzziperipherals.content.neural.PlayerNeuralHost;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

import cpw.mods.fml.common.Loader;
import dan200.computercraft.ComputerCraft;

/** N1/N2 server-thread registration and real registry lifecycle checks for the neural interface. */
final class NeuralChecks {

    private NeuralChecks() {}

    static void run(World world) {
        if (!Config.neuralEnabled) {
            return;
        }
        GameTestChecks.check("neural module is loaded", ModuleRegistry.isLoaded("neural"));
        GameTestChecks.check("neural interface item is registered", ContentRegistry.neuralInterface != null);
        if (ContentRegistry.neuralInterface == null) {
            return;
        }
        GameTestChecks.check(
            "neural interface item is a neural item",
            ContentRegistry.neuralInterface instanceof ItemNeuralInterface);
        GameTestChecks
            .check("neural host adapter is registered", AdapterRegistry.isRegistered("fuzziperipherals_neural_host"));
        GameTestChecks.check("N2 starts with no live neural hosts", NeuralHosts.size() == 0);

        if (Loader.isModLoaded("Baubles|Expanded")) {
            GameTestChecks.check(
                "neural interface uses the Baubles variant",
                ContentRegistry.neuralInterface instanceof ItemBaublesNeuralInterface);
            GameTestChecks.check("neural Baubles slot resolver is available", BaublesNeuralCompat.hasNeuralSlot());
            GameTestChecks.check(
                "neural dedicated brain slot is preferred",
                BaublesNeuralCompat.advertisedSlotType()
                    .equals(BaublesNeuralCompat.BRAIN_SLOT_TYPE));
            if (world instanceof WorldServer) {
                runN2((WorldServer) world);
                NeuralModuleChecks.run((WorldServer) world);
                NeuralControlModuleChecks.run((WorldServer) world);
                NeuralModuleBayChecks.run((WorldServer) world);
                NeuralLinkChecks.run((WorldServer) world);
            }
        }
    }

    private static void runN2(WorldServer world) {
        NeuralHostManager.resetForTest();
        FakePlayer fake = FakePlayerFactory.getMinecraft(world);
        ItemStack stack = new ItemStack(ContentRegistry.neuralInterface);
        try {
            BaublesNeuralCompat.setNeural(fake, stack);
            NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(fake));
            NeuralHostManager.scan(Collections.singletonList(fake));

            GameTestChecks
                .check("N2 worn neural activates a host", NeuralHostManager.hasActiveHost(fake.getUniqueID()));
            NeuralComputer computer = NeuralHostManager.getActiveComputer(fake.getUniqueID());
            PlayerNeuralHost host = NeuralHostManager.getActiveHost(fake.getUniqueID());
            GameTestChecks.check("N2 active computer is NeuralComputer", computer instanceof NeuralComputer);
            GameTestChecks.check("N2 active computer owns the fresh id", computer != null && computer.getID() > 0);
            GameTestChecks.check(
                "N2 active computer is in the CC registry",
                computer != null && ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()) == computer);
            GameTestChecks.check(
                "N2 host is in the live neural API registry",
                computer != null && NeuralHosts.get(computer.getID()) == host);
            GameTestChecks.check("N2 host is worn and owner-bound", host != null && host.isWorn());
            GameTestChecks.check("N2 host reports glasses unbound", host != null && !host.isBoundToGlasses());
            GameTestChecks.check(
                "N2 item persisted owner/host/computer identity",
                fake.getUniqueID()
                    .equals(NeuralNbt.getOwner(stack)) && NeuralNbt.getHostId(stack) != null
                    && NeuralNbt.getComputerId(stack) > 0);

            ContainerNeuralComputer container = null;
            if (computer != null && computer.getID() > 0) {
                FuzziGuiHandler handler = new FuzziGuiHandler();
                Object serverGui = handler.getServerGuiElement(
                    NeuralTerminalService.GUI_ID,
                    fake,
                    world,
                    computer.getInstanceID(),
                    computer.getID(),
                    0);
                GameTestChecks
                    .check("N3 server GUI creates a neural container", serverGui instanceof ContainerNeuralComputer);
                container = (ContainerNeuralComputer) serverGui;
                GameTestChecks.check(
                    "N3 neural container has live instance id",
                    container != null && container.getInstanceID() == computer.getInstanceID());
                GameTestChecks.check(
                    "N3 neural container accepts active owner",
                    container != null && container.canInteractWith(fake));
                GameTestChecks.check(
                    "N3 neural container rejects foreign instance",
                    handler.getServerGuiElement(
                        NeuralTerminalService.GUI_ID,
                        fake,
                        world,
                        computer.getInstanceID() + 500000,
                        computer.getID(),
                        0) == null);
            }

            if (computer != null && computer.getID() > 0) {
                ItemStack copy = stack.copy();
                fake.inventory.mainInventory[0] = copy;
                NeuralHostManager.scan(Collections.singletonList(fake));
                GameTestChecks.check(
                    "N2 duplicate stack deactivates the live host",
                    !NeuralHostManager.hasActiveHost(fake.getUniqueID()));
                GameTestChecks.check(
                    "N2 duplicate cleanup removes the registry computer",
                    ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()) == null);
                fake.inventory.mainInventory[0] = null;
                NeuralHostManager.scan(Collections.singletonList(fake));
                GameTestChecks.check(
                    "N2 removing the copy reactivates the host",
                    NeuralHostManager.hasActiveHost(fake.getUniqueID()));
            }

            NeuralComputer current = NeuralHostManager.getActiveComputer(fake.getUniqueID());
            int currentInstance = current == null ? -1 : current.getInstanceID();
            fake.inventory.mainInventory[0] = stack;
            BaublesNeuralCompat.setNeural(fake, null);
            NeuralHostManager.scan(Collections.singletonList(fake));
            GameTestChecks.check(
                "N2 unwear removes the live host",
                !NeuralHostManager.hasActiveHost(fake.getUniqueID()) && NeuralHosts.size() == 0);
            GameTestChecks.check(
                "N2 unwear removes the registry computer",
                currentInstance < 0 || ComputerCraft.serverComputerRegistry.get(currentInstance) == null);
            GameTestChecks.check(
                "N2 unwear preserves persistent identity",
                fake.getUniqueID()
                    .equals(NeuralNbt.getOwner(stack)) && NeuralNbt.getHostId(stack) != null
                    && NeuralNbt.getComputerId(stack) > 0);
            GameTestChecks.check(
                "N2 unwear clears runtime instance/session ids",
                !NeuralNbt.hasInstanceId(stack) && !NeuralNbt.hasSessionId(stack));
            GameTestChecks.check(
                "N3 neural container rejects after unwear",
                container != null && !container.canInteractWith(fake));
        } finally {
            fake.inventory.mainInventory[0] = null;
            BaublesNeuralCompat.setNeural(fake, null);
            NeuralHostManager.resetForTest();
        }
    }
}
