package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ICrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHand;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

class NeuralModuleBayTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private int oldMaxModules;
    private int oldRackSlots;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldMaxModules = Config.neuralMaxModules;
        oldRackSlots = Config.neuralRackSlots;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralMaxModules = 5;
        Config.neuralRackSlots = 3;
        HeldHands.resetForTest();
        RackModules.clear();
        TestPeripheralBayHardware.registerProviders();
    }

    @AfterEach
    void tearDown() {
        HeldHands.resetForTest();
        RackModules.clear();
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralRackSlots = oldRackSlots;
    }

    @Test
    void ownerOnlyOpenValidationAndGuiRouting() {
        World server = world(false);
        ItemStack claimed = claimedNeural(ALICE);
        EntityPlayerMP alice = player(ALICE, server, claimed);
        assertTrue(NeuralModuleBayService.canModify(alice, claimed));
        assertTrue(NeuralModuleBayService.tryOpen(alice, claimed));
        verify(alice).openGui(any(), eq(NeuralModuleBayService.GUI_ID), eq(server), eq(0), eq(0), eq(0));

        // The shared FuzziGuiHandler dispatcher routes the new GUI id without replacing handlers.
        FuzziGuiHandler handler = new FuzziGuiHandler();
        Object serverGui = handler.getServerGuiElement(NeuralModuleBayService.GUI_ID, alice, server, 0, 0, 0);
        assertTrue(serverGui instanceof ContainerNeuralModuleBay);
        assertNull(
            handler.getServerGuiElement(NeuralModuleBayService.GUI_ID, player(BOB, server, claimed), server, 0, 0, 0));

        // Non-owner, wrong item, oversized stack and wrong slot are rejected server-side. K3 claims an unowned
        // interface on first right-click and opens the bay for that player.
        EntityPlayerMP bob = player(BOB, server, claimed);
        assertFalse(NeuralModuleBayService.canModify(bob, claimed));
        assertFalse(NeuralModuleBayService.tryOpen(bob, claimed));
        verify(bob, never()).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());

        ItemStack unclaimed = new ItemStack(new ItemNeuralInterface());
        EntityPlayerMP unclaimedPlayer = player(ALICE, server, unclaimed);
        assertTrue(NeuralModuleBayService.tryOpen(unclaimedPlayer, unclaimed));
        assertEquals(ALICE, NeuralNbt.getOwner(unclaimed));
        assertEquals("Alice", NeuralNbt.getOwnerName(unclaimed));
        assertTrue(NeuralModuleBayService.canModify(unclaimedPlayer, unclaimed));
        verify(unclaimedPlayer).openGui(any(), eq(NeuralModuleBayService.GUI_ID), eq(server), eq(0), eq(0), eq(0));
        verify(unclaimedPlayer).addChatMessage(any());

        // K3: sneaking refuses the unowned claim/open path without claiming or opening.
        ItemStack sneakingStack = new ItemStack(new ItemNeuralInterface());
        EntityPlayerMP sneakingPlayer = player(ALICE, server, sneakingStack);
        when(sneakingPlayer.isSneaking()).thenReturn(true);
        assertFalse(NeuralModuleBayService.tryOpen(sneakingPlayer, sneakingStack));
        assertNull(NeuralNbt.getOwner(sneakingStack));
        verify(sneakingPlayer, never()).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());
        verify(sneakingPlayer, never()).addChatMessage(any());

        // K3 client container can open with stale unowned client NBT while server authority validates.
        ItemStack staleUnowned = new ItemStack(new ItemNeuralInterface());
        assertNotNull(NeuralModuleBayService.createClientContainer(alice, staleUnowned));
        assertNull(NeuralModuleBayService.createClientContainer(alice, new ItemStack(net.minecraft.init.Items.stick)));

        ItemStack stick = new ItemStack(net.minecraft.init.Items.stick);
        assertFalse(NeuralModuleBayService.canModify(alice, stick));

        ItemStack oversized = claimed.copy();
        oversized.stackSize = 2;
        assertFalse(NeuralModuleBayService.canModify(alice, oversized));

        ItemStack notHeld = claimedNeural(ALICE);
        alice.inventory.mainInventory[0] = notHeld;
        when(alice.getHeldItem()).thenReturn(notHeld);
        when(alice.getCurrentEquippedItem()).thenReturn(notHeld);
        when(alice.inventory.getCurrentItem()).thenReturn(notHeld);
        assertFalse(NeuralModuleBayService.tryOpen(alice, claimed));
        // Even if numeric slot resolves to a claimed item, it must be the actively held reference.
        assertNotNull(NeuralModuleBayService.createServerContainer(alice, 0));
        assertNull(NeuralModuleBayService.createServerContainer(alice, 1));
        assertSame(notHeld, NeuralModuleBayService.resolveClientStack(alice, 99));

        assertFalse(NeuralModuleBayService.isStackOwnedByPlayer(alice, claimed));
        assertTrue(NeuralModuleBayService.isStackOwnedByPlayer(alice, notHeld));
        assertFalse(NeuralModuleBayService.isStackOwnedByPlayer(alice, claimedNeural(ALICE)));

        World client = world(true);
        ItemStack staleClient = new ItemStack(new ItemNeuralInterface());
        EntityPlayerMP staleClientPlayer = player(ALICE, client, staleClient);
        assertSame(staleClient, NeuralModuleBayService.resolveClientStack(staleClientPlayer, 0));
        assertSame(staleClient, NeuralModuleBayService.resolveClientStack(staleClientPlayer, 99));
    }

    @Test
    void moduleSlotsInstallBothPhysicalItemsReturnExactNbtAndRejectAtomically() {
        ItemStack neural = bareNeural();
        World world = world(false);
        AtomicInteger changed = new AtomicInteger();
        NeuralModuleBayInventory inventory = new NeuralModuleBayInventory(neural, world, changed::incrementAndGet);
        assertEquals(5, inventory.getModuleSlotCount());
        assertEquals(3, inventory.getBaySlotCount());
        assertEquals(8, inventory.getSizeInventory());
        assertEquals(1, inventory.getInventoryStackLimit());

        ItemStack kinetic = TestNeuralModuleItems.neuralControlStack();
        kinetic.setTagCompound(marker("kinetic-nbt"));
        ItemStack bay = TestNeuralModuleItems.peripheralBayStack();
        bay.setTagCompound(marker("bay-nbt"));

        assertTrue(inventory.isItemValidForSlot(0, kinetic));
        assertTrue(inventory.isItemValidForSlot(0, bay));
        assertFalse(inventory.isItemValidForSlot(0, new ItemStack(net.minecraft.init.Items.stick)));
        assertFalse(inventory.isItemValidForSlot(0, TestPeripheralBayHardware.excludedStack()));

        inventory.setInventorySlotContents(0, kinetic);
        inventory.setInventorySlotContents(1, bay);
        assertTrue(changed.get() >= 2);
        assertEquals(
            "kinetic-nbt",
            inventory.getStackInSlot(0)
                .getTagCompound()
                .getString("marker"));
        assertEquals(
            "bay-nbt",
            inventory.getStackInSlot(1)
                .getTagCompound()
                .getString("marker"));
        assertEquals(
            Arrays.asList(NeuralModuleItems.NEURAL_CONTROL_MODULE_ID, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID),
            NeuralModuleStorage.listModules(neural));

        // Defensive copy on reads does not mutate stored NBT.
        ItemStack read = inventory.getStackInSlot(0);
        read.getTagCompound()
            .setString("marker", "mutated");
        assertEquals(
            "kinetic-nbt",
            inventory.getStackInSlot(0)
                .getTagCompound()
                .getString("marker"));

        String before = neural.getTagCompound()
            .toString();
        // Wrong item, duplicate module type, oversized stack and malformed bay NBT are rejected atomically.
        inventory.setInventorySlotContents(2, new ItemStack(net.minecraft.init.Items.stick));
        inventory.setInventorySlotContents(2, TestNeuralModuleItems.neuralControlStack());
        ItemStack oversized = TestNeuralModuleItems.neuralControlStack();
        oversized.stackSize = 2;
        inventory.setInventorySlotContents(2, oversized);
        ItemStack malformedBay = TestNeuralModuleItems.peripheralBayStack();
        NBTTagCompound malformed = new NBTTagCompound();
        malformed.setString(PeripheralBayStorage.BAY_TAG, "not-a-compound");
        malformedBay.setTagCompound(malformed);
        inventory.setInventorySlotContents(2, malformedBay);
        assertEquals(
            before,
            neural.getTagCompound()
                .toString());
        assertNull(inventory.getStackInSlot(2));

        // Replacing an existing slot rejects duplicates without mutating entries.
        inventory.setInventorySlotContents(1, TestNeuralModuleItems.neuralControlStack());
        assertEquals(
            before,
            neural.getTagCompound()
                .toString());

        // Removing returns the exact stored stack with NBT and prunes the entry.
        ItemStack removedKinetic = inventory.decrStackSize(0, 1);
        assertNotNull(removedKinetic);
        assertEquals(
            "kinetic-nbt",
            removedKinetic.getTagCompound()
                .getString("marker"));
        assertEquals(
            1,
            NeuralModuleStorage.listModules(neural)
                .size());
        assertFalse(NeuralModuleStorage.hasModule(neural, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));

        // Removing a module item from an empty slot is a safe no-op; reinsertion restores exact NBT.
        assertNull(inventory.decrStackSize(4, 1));
        inventory.setInventorySlotContents(0, removedKinetic);
        assertEquals(
            "kinetic-nbt",
            inventory.getStackInSlot(0)
                .getTagCompound()
                .getString("marker"));
    }

    @Test
    void bayHardwareSlotsRejectInvalidItemsAndPreserveContentsAcrossModuleRemoval() {
        ItemStack neural = bareNeural();
        World world = world(false);
        NeuralModuleBayInventory inventory = new NeuralModuleBayInventory(neural, world, null);
        assertFalse(inventory.isBayInstalled());
        assertFalse(
            inventory.isItemValidForSlot(inventory.getModuleSlotCount(), TestPeripheralBayHardware.acceptedStack()));

        ItemStack bayItem = TestNeuralModuleItems.peripheralBayStack();
        inventory.setInventorySlotContents(0, bayItem);
        assertTrue(inventory.isBayInstalled());
        int baySlot0 = inventory.getModuleSlotCount();

        ItemStack sensor = TestPeripheralBayHardware.acceptedStack();
        sensor.setTagCompound(marker("sensor-nbt"));
        assertTrue(inventory.isItemValidForSlot(baySlot0, sensor));
        assertFalse(inventory.isItemValidForSlot(baySlot0, TestPeripheralBayHardware.excludedStack()));
        assertFalse(inventory.isItemValidForSlot(baySlot0, TestPeripheralBayHardware.filteredStack()));
        assertFalse(inventory.isItemValidForSlot(baySlot0, new ItemStack(net.minecraft.init.Items.stick)));

        inventory.setInventorySlotContents(baySlot0, sensor);
        assertNotNull(inventory.getStackInSlot(baySlot0));
        assertEquals(
            "sensor-nbt",
            inventory.getStackInSlot(baySlot0)
                .getTagCompound()
                .getString("marker"));
        ItemStack storedBay = NeuralModuleStorage.getStack(neural, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID);
        assertNotNull(storedBay);
        assertEquals(1, PeripheralBayStorage.size(storedBay));
        assertEquals(
            "sensor-nbt",
            PeripheralBayStorage.getHardware(storedBay, 0)
                .getTagCompound()
                .getString("marker"));

        String before = neural.getTagCompound()
            .toString();
        inventory.setInventorySlotContents(baySlot0 + 1, TestPeripheralBayHardware.excludedStack());
        inventory.setInventorySlotContents(baySlot0 + 1, TestPeripheralBayHardware.filteredStack());
        ItemStack oversizedHardware = TestPeripheralBayHardware.acceptedStack();
        oversizedHardware.stackSize = 2;
        inventory.setInventorySlotContents(baySlot0 + 1, oversizedHardware);
        assertEquals(
            before,
            neural.getTagCompound()
                .toString());

        // Hidden slots cannot be written past the configured capacity.
        Config.neuralRackSlots = 1;
        NeuralModuleBayInventory capped = new NeuralModuleBayInventory(neural, world, null);
        assertFalse(
            capped.isItemValidForSlot(capped.getModuleSlotCount() + 1, TestPeripheralBayHardware.acceptedStack()));
        Config.neuralRackSlots = 3;

        // Removing the module returns the bay item with all nested hardware stacks/NBT preserved.
        ItemStack removedBay = inventory.decrStackSize(0, 1);
        assertNotNull(removedBay);
        assertEquals(
            NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME,
            ((ItemNeuralModule) removedBay.getItem()).getRegistryItemName());
        assertEquals(1, PeripheralBayStorage.size(removedBay));
        assertEquals(
            "sensor-nbt",
            PeripheralBayStorage.getHardware(removedBay, 0)
                .getTagCompound()
                .getString("marker"));
        assertFalse(inventory.isBayInstalled());
        assertNull(inventory.getStackInSlot(baySlot0));
        assertFalse(inventory.isItemValidForSlot(baySlot0, TestPeripheralBayHardware.acceptedStack()));

        // Reinsertion restores the hardware slots from the bay item's own NBT.
        inventory.setInventorySlotContents(0, removedBay);
        assertTrue(inventory.isBayInstalled());
        assertNotNull(inventory.getStackInSlot(baySlot0));
        assertEquals(
            "sensor-nbt",
            inventory.getStackInSlot(baySlot0)
                .getTagCompound()
                .getString("marker"));

        ItemStack removedHardware = inventory.decrStackSize(baySlot0, 1);
        assertNotNull(removedHardware);
        assertEquals(
            "sensor-nbt",
            removedHardware.getTagCompound()
                .getString("marker"));
        assertTrue(
            PeripheralBayStorage
                .readEntries(NeuralModuleStorage.getStack(neural, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID))
                .isEmpty());
        assertNull(inventory.getStackInSlot(baySlot0));
    }

    @Test
    void moduleSlotsPersistAcrossCopyRestartAndContainerTransferAndCapacityBoundaries() {
        ItemStack neural = bareNeural();
        NeuralNbt.setOwner(neural, ALICE);
        World world = world(false);
        NeuralModuleBayInventory inventory = new NeuralModuleBayInventory(neural, world, null);
        ItemStack kinetic = TestNeuralModuleItems.neuralControlStack();
        kinetic.setTagCompound(marker("persist"));
        inventory.setInventorySlotContents(0, kinetic);

        ItemStack copy = neural.copy();
        assertEquals(NeuralModuleStorage.listModules(neural), NeuralModuleStorage.listModules(copy));
        assertEquals(
            "persist",
            NeuralModuleStorage.getStack(copy, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID)
                .getTagCompound()
                .getString("marker"));

        // Simulated restart/drop NBT payload copy remains readable.
        NBTTagCompound modules = NeuralNbt.getModules(neural);
        ItemStack reloaded = bareNeural();
        NeuralNbt.setModules(reloaded, modules);
        assertEquals(
            "persist",
            new NeuralModuleBayInventory(reloaded, world, null).getStackInSlot(0)
                .getTagCompound()
                .getString("marker"));

        // Container exposes module + bay + player slots with stack limits and transfer.
        EntityPlayerMP player = player(ALICE, world, neural);
        ContainerNeuralModuleBay container = NeuralModuleBayService.createServerContainer(player, 0);
        assertNotNull(container);
        assertEquals(5 + 3 + 36, container.inventorySlots.size());
        assertEquals(
            1,
            container.getSlot(0)
                .getSlotStackLimit());
        assertTrue(container.canInteractWith(player));

        // Shift-like transfer from player hotbar into module slot then back to inventory.
        ItemStack playerBay = TestNeuralModuleItems.peripheralBayStack();
        player.inventory.mainInventory[9] = playerBay;
        ItemStack moved = container.transferStackInSlot(player, 5 + 3);
        assertNotNull(moved);
        assertEquals(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID, ((ItemNeuralModule) moved.getItem()).getModuleId());
        assertTrue(NeuralModuleStorage.hasModule(neural, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID));
        assertNull(player.inventory.mainInventory[9]);

        // Capacity boundary: a one-slot config replaces the existing module atomically without exceeding capacity.
        Config.neuralMaxModules = 1;
        ItemStack capacityNeural = bareNeural();
        NeuralModuleBayInventory capped = new NeuralModuleBayInventory(capacityNeural, world, null);
        assertTrue(
            NeuralModuleStorage.install(
                capacityNeural,
                NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
                TestNeuralModuleItems.neuralControlStack(),
                null));
        capped.setInventorySlotContents(0, TestNeuralModuleItems.peripheralBayStack());
        assertEquals(
            java.util.Collections.singletonList(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID),
            NeuralModuleStorage.listModules(capacityNeural));
        assertFalse(NeuralModuleStorage.hasModule(capacityNeural, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));
        assertNotNull(capped.decrStackSize(0, 1));
        assertTrue(
            NeuralModuleStorage.listModules(capacityNeural)
                .isEmpty());
        capped.setInventorySlotContents(0, TestNeuralModuleItems.neuralControlStack());
        assertTrue(NeuralModuleStorage.hasModule(capacityNeural, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));
    }

    @Test
    void shiftClickTransferMovesModuleAndClearsSourceOnServerAndClient() {
        for (boolean remote : new boolean[] { false, true }) {
            World world = world(remote);
            ItemStack neural = claimedNeural(ALICE);
            EntityPlayerMP player = player(ALICE, world, neural);
            ItemStack kinetic = TestNeuralModuleItems.neuralControlStack();
            player.inventory.mainInventory[9] = kinetic;
            ContainerNeuralModuleBay container = new ContainerNeuralModuleBay(player, neural, 0);
            int sourceSlot = 5 + 3;
            ICrafting crafter = mock(ICrafting.class);
            container.addCraftingToCrafters(crafter);
            ItemStack moved = container.slotClick(sourceSlot, 0, 1, player);
            assertNotNull(moved);
            assertNull(player.inventory.mainInventory[9]);
            assertNotNull(
                container.getBayInventory()
                    .getStackInSlot(0));
            assertEquals(
                NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
                ((ItemNeuralModule) moved.getItem()).getModuleId());
            if (!remote) {
                verify(crafter).sendSlotContents(eq(container), eq(sourceSlot), isNull());
            }
        }
    }

    @Test
    void standalonePeripheralBayShiftClickClearsSourceAndSyncsServer() {
        for (boolean remote : new boolean[] { false, true }) {
            World world = world(remote);
            ItemStack bay = TestNeuralModuleItems.peripheralBayStack();
            EntityPlayerMP player = player(ALICE, world, bay);
            ItemStack accepted = TestPeripheralBayHardware.acceptedStack();
            player.inventory.mainInventory[9] = accepted;
            ContainerPeripheralBayItem container = new ContainerPeripheralBayItem(player, bay, 0);
            ICrafting crafter = mock(ICrafting.class);
            container.addCraftingToCrafters(crafter);
            int sourceSlot = container.getBaySlotCount();
            ItemStack moved = container.slotClick(sourceSlot, 0, 1, player);
            assertNotNull(moved);
            assertNull(player.inventory.mainInventory[9]);
            assertNotNull(
                container.getBayInventory()
                    .getStackInSlot(0));
            if (!remote) {
                verify(crafter).sendSlotContents(eq(container), eq(sourceSlot), isNull());
            }
        }
    }

    @Test
    void clientPredictionCompactsModuleAndHardwareSlotsAndRejectsOversizedInsertion() {
        World clientWorld = world(true);
        ItemStack clientNeural = bareNeural();
        NeuralModuleBayInventory client = new NeuralModuleBayInventory(clientNeural, clientWorld, null);
        ItemStack bay = TestNeuralModuleItems.peripheralBayStack();
        client.setInventorySlotContents(0, bay);
        client.setInventorySlotContents(1, TestNeuralModuleItems.neuralControlStack());

        ItemStack removedBay = client.decrStackSize(0, 1);
        assertNotNull(removedBay);
        assertEquals(
            NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
            ((ItemNeuralModule) client.getStackInSlot(0)
                .getItem()).getModuleId());
        assertNull(client.getStackInSlot(1));
        assertFalse(client.isBayInstalled());

        ItemStack oversizedHardware = TestPeripheralBayHardware.acceptedStack();
        oversizedHardware.stackSize = 2;
        assertFalse(client.isItemValidForSlot(client.getModuleSlotCount(), oversizedHardware));
        assertFalse(client.isItemValidForSlot(0, oversizedHardware));

        ItemStack standalone = TestNeuralModuleItems.peripheralBayStack();
        PeripheralBayItemInventory standaloneInventory = new PeripheralBayItemInventory(standalone, clientWorld, null);
        standaloneInventory.setInventorySlotContents(0, TestPeripheralBayHardware.acceptedStack());
        standaloneInventory.setInventorySlotContents(1, TestPeripheralBayHardware.acceptedStack());
        assertNotNull(standaloneInventory.decrStackSize(0, 1));
        assertNotNull(standaloneInventory.getStackInSlot(0));
        assertNull(standaloneInventory.getStackInSlot(1));
    }

    @Test
    void clientSyncRefreshesBayHardwareSlotsWhenPeripheralBayModuleIsInstalledOrRemoved() {
        World serverWorld = world(false);
        World clientWorld = world(true);
        ItemStack serverNeural = bareNeural();
        NeuralModuleBayInventory server = new NeuralModuleBayInventory(serverNeural, serverWorld, null);
        ItemStack clientNeural = bareNeural();
        NeuralModuleBayInventory client = new NeuralModuleBayInventory(clientNeural, clientWorld, null);

        ItemStack bay = TestNeuralModuleItems.peripheralBayStack();
        ItemStack sensor = TestPeripheralBayHardware.acceptedStack();
        sensor.setTagCompound(marker("bay-sensor"));
        assertTrue(PeripheralBayStorage.setHardware(bay, 0, sensor, serverWorld));

        // Only the module-slot snapshot is needed to refresh the nested bay hardware slots on the client.
        server.setInventorySlotContents(0, bay);
        client.setInventorySlotContents(0, server.getStackInSlot(0));
        assertTrue(client.isBayInstalled());
        ItemStack clientHardware = client.getStackInSlot(client.getModuleSlotCount());
        assertNotNull(clientHardware);
        assertEquals(
            "bay-sensor",
            clientHardware.getTagCompound()
                .getString("marker"));

        // Removing the module clears the client bay hardware cache immediately.
        assertNotNull(server.decrStackSize(0, 1));
        client.setInventorySlotContents(0, server.getStackInSlot(0));
        assertFalse(client.isBayInstalled());
        assertNull(client.getStackInSlot(client.getModuleSlotCount()));

        // Hardware-slot updates also keep the cached bay module stack in sync for later module rebuilds.
        server.setInventorySlotContents(0, bay);
        client.setInventorySlotContents(0, server.getStackInSlot(0));
        ItemStack environment = TestPeripheralBayHardware.acceptedStack();
        environment.setTagCompound(marker("bay-environment"));
        server.setInventorySlotContents(server.getModuleSlotCount() + 1, environment);
        client.setInventorySlotContents(
            client.getModuleSlotCount() + 1,
            server.getStackInSlot(server.getModuleSlotCount() + 1));
        assertEquals(
            "bay-environment",
            PeripheralBayStorage
                .getHardware(NeuralModuleStorage.getStack(clientNeural, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID), 1)
                .getTagCompound()
                .getString("marker"));
        client.setInventorySlotContents(0, server.getStackInSlot(0));
        assertEquals(
            "bay-environment",
            client.getStackInSlot(client.getModuleSlotCount() + 1)
                .getTagCompound()
                .getString("marker"));
    }

    @Test
    void clientSyncMirrorsServerSlotSnapshotsIntoNbtWithoutStaleDuplicates() {
        World serverWorld = world(false);
        World clientWorld = world(true);
        ItemStack serverNeural = bareNeural();
        NeuralModuleBayInventory server = new NeuralModuleBayInventory(serverNeural, serverWorld, null);

        ItemStack kinetic = TestNeuralModuleItems.neuralControlStack();
        kinetic.setTagCompound(marker("k"));
        ItemStack bay = TestNeuralModuleItems.peripheralBayStack();
        bay.setTagCompound(marker("b"));
        server.setInventorySlotContents(0, kinetic);
        server.setInventorySlotContents(1, bay);

        ItemStack clientNeural = serverNeural.copy();
        NeuralModuleBayInventory client = new NeuralModuleBayInventory(clientNeural, clientWorld, null);
        assertEquals(
            2,
            NeuralModuleStorage.listModules(clientNeural)
                .size());

        // Defensive copies on client reads.
        ItemStack clientRead = client.getStackInSlot(0);
        clientRead.getTagCompound()
            .setString("marker", "client-mutation");
        assertEquals(
            "k",
            client.getStackInSlot(0)
                .getTagCompound()
                .getString("marker"));

        // Server removes slot 0 so compacted server slots become [bay, null]. Applying those snapshots in index
        // order to the client must not leave a stale kinetic entry or reject the bay as a transient duplicate.
        assertNotNull(server.decrStackSize(0, 1));
        client.setInventorySlotContents(0, server.getStackInSlot(0));
        client.setInventorySlotContents(1, server.getStackInSlot(1));
        assertEquals(
            java.util.Collections.singletonList(NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID),
            NeuralModuleStorage.listModules(clientNeural));
        assertEquals(
            NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME,
            ((ItemNeuralModule) client.getStackInSlot(0)
                .getItem()).getRegistryItemName());
        assertNull(client.getStackInSlot(1));
        assertEquals(
            "b",
            NeuralModuleStorage.getStack(clientNeural, NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID)
                .getTagCompound()
                .getString("marker"));
    }

    @Test
    void neuralInterfaceRightClickOpensBayForClaimedOwnerOnly() {
        World server = world(false);
        ItemStack claimed = claimedNeural(ALICE);
        EntityPlayerMP alice = player(ALICE, server, claimed);
        ItemNeuralInterface item = (ItemNeuralInterface) claimed.getItem();
        ItemStack result = item.onItemRightClick(claimed, server, alice);
        assertSame(claimed, result);
        verify(alice).openGui(any(), eq(NeuralModuleBayService.GUI_ID), eq(server), eq(0), eq(0), eq(0));

        // K3: first right-click claims an unowned interface, confirms in chat and opens the bay.
        ItemStack unclaimed = new ItemStack(item);
        EntityPlayerMP unclaimedPlayer = player(ALICE, server, unclaimed);
        ItemStack claimResult = item.onItemRightClick(unclaimed, server, unclaimedPlayer);
        assertSame(unclaimed, claimResult);
        assertEquals(ALICE, NeuralNbt.getOwner(unclaimed));
        assertEquals("Alice", NeuralNbt.getOwnerName(unclaimed));
        verify(unclaimedPlayer).addChatMessage(any());
        verify(unclaimedPlayer).openGui(any(), eq(NeuralModuleBayService.GUI_ID), eq(server), eq(0), eq(0), eq(0));

        // A foreign-owned interface is still denied to another player.
        ItemStack foreign = claimedNeural(BOB);
        EntityPlayerMP aliceHoldingForeign = player(ALICE, server, foreign);
        item.onItemRightClick(foreign, server, aliceHoldingForeign);
        assertEquals(BOB, NeuralNbt.getOwner(foreign));
        verify(aliceHoldingForeign, never()).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());
        verify(aliceHoldingForeign).addChatMessage(any());
    }

    @Test
    void neuralInterfaceUseAndUseFirstOpenBayOnServerOnly() {
        World server = world(false);
        ItemStack claimed = claimedNeural(ALICE);
        EntityPlayerMP alice = player(ALICE, server, claimed);
        ItemNeuralInterface item = (ItemNeuralInterface) claimed.getItem();
        assertTrue(item.onItemUseFirst(claimed, alice, server, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        verify(alice).openGui(any(), eq(NeuralModuleBayService.GUI_ID), eq(server), eq(0), eq(0), eq(0));

        // Client-side callbacks must not open locally or consume the server packet before it is sent.
        World client = world(true);
        ItemStack clientClaimed = claimedNeural(ALICE);
        EntityPlayerMP clientPlayer = player(ALICE, client, clientClaimed);
        assertFalse(item.onItemUseFirst(clientClaimed, clientPlayer, client, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        assertFalse(item.onItemUse(clientClaimed, clientPlayer, client, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        verify(clientPlayer, never()).openGui(any(), anyInt(), any(), anyInt(), anyInt(), anyInt());

        ItemStack direct = claimedNeural(ALICE);
        EntityPlayerMP directPlayer = player(ALICE, server, direct);
        assertTrue(item.onItemUse(direct, directPlayer, server, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        verify(directPlayer).openGui(any(), eq(NeuralModuleBayService.GUI_ID), eq(server), eq(0), eq(0), eq(0));

        ItemStack unclaimed = new ItemStack(item);
        EntityPlayerMP unclaimedPlayer = player(ALICE, server, unclaimed);
        assertTrue(item.onItemUseFirst(unclaimed, unclaimedPlayer, server, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        assertEquals(ALICE, NeuralNbt.getOwner(unclaimed));
        verify(unclaimedPlayer).openGui(any(), eq(NeuralModuleBayService.GUI_ID), eq(server), eq(0), eq(0), eq(0));
        verify(unclaimedPlayer).addChatMessage(any());

        ItemNeuralModule moduleItem = new ItemNeuralModule(
            NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
            NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME);
        ItemStack moduleStack = new ItemStack(moduleItem);
        EntityPlayerMP modulePlayer = player(ALICE, server, moduleStack);
        moduleItem.onItemRightClick(moduleStack, server, modulePlayer);
        verify(modulePlayer).openGui(any(), eq(PeripheralBayItemService.GUI_ID), eq(server), eq(0), eq(0), eq(0));

        ItemNeuralModule controlItem = new ItemNeuralModule(
            NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
            NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME);
        ItemStack neuralControlStack = new ItemStack(controlItem);
        EntityPlayerMP controlPlayer = player(ALICE, server, neuralControlStack);
        controlItem.onItemRightClick(neuralControlStack, server, controlPlayer);
        verify(controlPlayer).addChatMessage(any());
    }

    @Test
    void heldItemsInOffhandOpenTheirGuisWithOffhandSentinel() {
        World server = world(false);
        ItemStack claimed = claimedNeural(ALICE);
        ItemStack bay = new ItemStack(
            new ItemNeuralModule(
                NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
                NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME));
        final ItemStack[] currentOff = new ItemStack[] { claimed };
        HeldHands.setAccessForTest(new HeldHands.Access() {

            @Override
            public HeldHand activeHand(EntityPlayer player) {
                return HeldHand.OFF_HAND;
            }

            @Override
            public ItemStack mainStack(EntityPlayer player) {
                return null;
            }

            @Override
            public ItemStack offStack(EntityPlayer player) {
                return currentOff[0];
            }

            @Override
            public void registerOffhandPriority(Class<? extends net.minecraft.item.Item> itemClass) {}
        });
        EntityPlayerMP alice = player(ALICE, server, null);
        assertTrue(NeuralModuleBayService.tryOpen(alice, claimed));
        verify(alice).openGui(
            any(),
            eq(NeuralModuleBayService.GUI_ID),
            eq(server),
            eq(NeuralModuleBayService.OFFHAND_SLOT),
            eq(0),
            eq(0));
        assertSame(claimed, NeuralModuleBayService.resolveClientStack(alice, NeuralModuleBayService.OFFHAND_SLOT));
        assertTrue(NeuralModuleBayService.createServerContainer(alice, NeuralModuleBayService.OFFHAND_SLOT) != null);

        currentOff[0] = bay;
        assertTrue(PeripheralBayItemService.tryOpen(alice, bay));
        verify(alice).openGui(
            any(),
            eq(PeripheralBayItemService.GUI_ID),
            eq(server),
            eq(PeripheralBayItemService.OFFHAND_SLOT),
            eq(0),
            eq(0));
        assertSame(bay, PeripheralBayItemService.resolveClientStack(alice, PeripheralBayItemService.OFFHAND_SLOT));
        assertTrue(
            PeripheralBayItemService.createServerContainer(alice, PeripheralBayItemService.OFFHAND_SLOT) != null);
    }

    @Test
    void peripheralBayItemOpensStandaloneHardwareGuiAndStoresHardware() throws Exception {
        World server = world(false);
        ItemNeuralModule bayItem = new ItemNeuralModule(
            NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
            NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME);
        ItemStack bayStack = new ItemStack(bayItem);
        EntityPlayerMP alice = player(ALICE, server, bayStack);
        ItemStack rightClick = bayItem.onItemRightClick(bayStack, server, alice);
        assertSame(bayStack, rightClick);
        verify(alice).openGui(any(), eq(PeripheralBayItemService.GUI_ID), eq(server), eq(0), eq(0), eq(0));

        assertTrue(bayItem.onItemUseFirst(bayStack, alice, server, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        assertTrue(bayItem.onItemUse(bayStack, alice, server, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));

        World client = world(true);
        ItemStack clientBay = new ItemStack(bayItem);
        EntityPlayerMP clientPlayer = player(ALICE, client, clientBay);
        assertFalse(bayItem.onItemUseFirst(clientBay, clientPlayer, client, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        assertFalse(bayItem.onItemUse(clientBay, clientPlayer, client, 1, 2, 3, 1, 0.5F, 0.5F, 0.5F));
        assertSame(clientBay, PeripheralBayItemService.resolveClientStack(clientPlayer, 0));
        assertNull(
            PeripheralBayItemService
                .resolveClientStack(player(ALICE, client, new ItemStack(new ItemNeuralInterface())), 0));

        assertTrue(PeripheralBayItemService.canModify(alice, bayStack));
        assertFalse(PeripheralBayItemService.canModify(alice, new ItemStack(new ItemNeuralInterface())));
        assertFalse(
            PeripheralBayItemService.canModify(
                alice,
                new ItemStack(
                    controlItem(
                        NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
                        NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME))));

        FuzziGuiHandler handler = new FuzziGuiHandler();
        Object serverGui = handler.getServerGuiElement(PeripheralBayItemService.GUI_ID, alice, server, 0, 0, 0);
        assertTrue(serverGui instanceof ContainerPeripheralBayItem);
        ContainerPeripheralBayItem container = (ContainerPeripheralBayItem) serverGui;
        PeripheralBayItemInventory inventory = container.getBayInventory();
        assertEquals(3, inventory.getBaySlotCount());
        assertEquals(1, inventory.getInventoryStackLimit());

        ItemStack accepted = TestPeripheralBayHardware.acceptedStack();
        assertTrue(inventory.isItemValidForSlot(0, accepted));
        assertFalse(inventory.isItemValidForSlot(0, TestPeripheralBayHardware.filteredStack()));
        assertFalse(inventory.isItemValidForSlot(0, TestPeripheralBayHardware.excludedStack()));
        ItemStack oversized = accepted.copy();
        oversized.stackSize = 2;
        assertFalse(inventory.isItemValidForSlot(0, oversized));
        assertFalse(inventory.isItemValidForSlot(-1, accepted));
        assertFalse(inventory.isItemValidForSlot(99, accepted));

        inventory.setInventorySlotContents(0, accepted);
        assertEquals(1, PeripheralBayStorage.size(bayStack));
        ItemStack stored = PeripheralBayStorage.getHardware(bayStack, 0);
        assertNotNull(stored);
        assertEquals(TestPeripheralBayHardware.ACCEPTED_ITEM, stored.getItem());
        assertEquals(
            TestPeripheralBayHardware.ACCEPTED_ITEM,
            inventory.getStackInSlot(0)
                .getItem());
        assertNotSame(inventory.getStackInSlot(0), stored);
        assertEquals(1, inventory.getStackInSlot(0).stackSize);

        ItemStack removed = inventory.decrStackSize(0, 1);
        assertNotNull(removed);
        assertEquals(TestPeripheralBayHardware.ACCEPTED_ITEM, removed.getItem());
        assertEquals(0, PeripheralBayStorage.size(bayStack));

        inventory.setInventorySlotContents(0, accepted);
        inventory.setInventorySlotContents(0, TestPeripheralBayHardware.filteredStack());
        assertEquals(1, PeripheralBayStorage.size(bayStack));
        assertEquals(
            TestPeripheralBayHardware.ACCEPTED_ITEM,
            PeripheralBayStorage.getHardware(bayStack, 0)
                .getItem());

        World remote = world(true);
        ItemStack clientStandalone = new ItemStack(bayItem);
        EntityPlayerMP remotePlayer = player(ALICE, remote, clientStandalone);
        assertSame(clientStandalone, PeripheralBayItemService.resolveClientStack(remotePlayer, 0));
        PeripheralBayItemInventory remoteInventory = new PeripheralBayItemInventory(clientStandalone, remote, () -> {});
        remoteInventory.setInventorySlotContents(0, accepted);
        assertEquals(1, PeripheralBayStorage.size(clientStandalone));
    }

    @Test
    void heldItemContainersFollowServerUsePacketStackCopy() {
        World server = world(false);

        ItemStack neural = claimedNeural(ALICE);
        EntityPlayerMP alice = player(ALICE, server, neural);
        ContainerNeuralModuleBay moduleBay = NeuralModuleBayService.createServerContainer(alice, 0);
        assertNotNull(moduleBay);
        ItemStack neuralCopy = neural.copy();
        replaceHeldStack(alice, neuralCopy);
        assertTrue(moduleBay.canInteractWith(alice));
        moduleBay.getBayInventory()
            .setInventorySlotContents(0, TestNeuralModuleItems.neuralControlStack());
        assertTrue(NeuralModuleStorage.hasModule(neuralCopy, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));
        assertFalse(NeuralModuleStorage.hasModule(neural, NeuralModuleItems.NEURAL_CONTROL_MODULE_ID));

        ItemStack bayStack = TestNeuralModuleItems.peripheralBayStack();
        EntityPlayerMP bob = player(BOB, server, bayStack);
        ContainerPeripheralBayItem bayContainer = PeripheralBayItemService.createServerContainer(bob, 0);
        assertNotNull(bayContainer);
        ItemStack bayCopy = bayStack.copy();
        replaceHeldStack(bob, bayCopy);
        assertTrue(bayContainer.canInteractWith(bob));
        bayContainer.getBayInventory()
            .setInventorySlotContents(0, TestPeripheralBayHardware.acceptedStack());
        assertEquals(1, PeripheralBayStorage.size(bayCopy));
        assertEquals(0, PeripheralBayStorage.size(bayStack));
    }

    private static void replaceHeldStack(EntityPlayerMP player, ItemStack replacement) {
        player.inventory.mainInventory[player.inventory.currentItem] = replacement;
        when(player.getHeldItem()).thenReturn(replacement);
        when(player.getCurrentEquippedItem()).thenReturn(replacement);
        when(player.inventory.getCurrentItem()).thenReturn(replacement);
    }

    private static ItemNeuralModule controlItem(String id, String name) {
        return new ItemNeuralModule(id, name);
    }

    private static NBTTagCompound marker(String value) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("marker", value);
        return tag;
    }

    private static ItemStack bareNeural() {
        return new ItemStack(new ItemNeuralInterface());
    }

    private static ItemStack claimedNeural(UUID owner) {
        ItemStack stack = bareNeural();
        NeuralNbt.setOwner(stack, owner);
        return stack;
    }

    private static World world(boolean remote) {
        World world = mock(World.class);
        world.isRemote = remote;
        return world;
    }

    private static EntityPlayerMP player(UUID uuid, World world, ItemStack held) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getHeldItem()).thenReturn(held);
        when(player.getCurrentEquippedItem()).thenReturn(held);
        player.worldObj = world;
        final InventoryPlayer inventory = mock(InventoryPlayer.class);
        inventory.mainInventory = new ItemStack[36];
        inventory.armorInventory = new ItemStack[4];
        inventory.currentItem = 0;
        if (held != null) {
            inventory.mainInventory[0] = held;
        }
        when(inventory.getCurrentItem()).thenReturn(held);
        when(inventory.getStackInSlot(anyInt())).thenAnswer(invocation -> {
            int index = (Integer) invocation.getArgument(0);
            return index >= 0 && index < inventory.mainInventory.length ? inventory.mainInventory[index] : null;
        });
        org.mockito.Mockito.doAnswer(invocation -> {
            int index = (Integer) invocation.getArgument(0);
            ItemStack value = invocation.getArgument(1);
            if (index >= 0 && index < inventory.mainInventory.length) {
                inventory.mainInventory[index] = value;
            }
            return null;
        })
            .when(inventory)
            .setInventorySlotContents(anyInt(), any());
        when(inventory.getInventoryStackLimit()).thenReturn(64);
        when(inventory.isItemValidForSlot(anyInt(), any())).thenReturn(true);
        when(inventory.getSizeInventory()).thenReturn(36);
        player.inventory = inventory;
        player.isDead = false;
        return player;
    }
}
