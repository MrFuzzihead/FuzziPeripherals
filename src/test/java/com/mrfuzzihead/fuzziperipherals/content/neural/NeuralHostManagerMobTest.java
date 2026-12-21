package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralHostManagerMobTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private final AtomicInteger nextComputerId = new AtomicInteger(1000);
    private final AtomicInteger allocationCalls = new AtomicInteger();

    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldAudit;
    private boolean oldDocs;
    private boolean oldKineticEnabled;
    private boolean oldKineticTeleport;
    private boolean oldKineticExplode;
    private boolean oldKineticTargeting;
    private int oldKineticMaxActions;
    private int oldKineticCooldown;
    private int oldMaxModules;
    private int oldMaxDataBytes;
    private String[] oldAllowlist;
    private String[] oldDenylist;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldAudit = Config.neuralAuditLog;
        oldDocs = Config.docsEnabled;
        oldKineticEnabled = Config.neuralControlEnabled;
        oldKineticTeleport = Config.neuralControlTeleportEnabled;
        oldKineticExplode = Config.neuralControlExplodeEnabled;
        oldKineticTargeting = Config.neuralControlTargetingEnabled;
        oldKineticMaxActions = Config.neuralControlMaxActionsPerSecond;
        oldKineticCooldown = Config.neuralControlActionCooldownTicks;
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;

        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralAuditLog = false;
        Config.docsEnabled = false;
        Config.neuralControlEnabled = false;
        Config.neuralControlTeleportEnabled = false;
        Config.neuralControlExplodeEnabled = false;
        Config.neuralControlTargetingEnabled = false;
        Config.neuralControlMaxActionsPerSecond = 4;
        Config.neuralControlActionCooldownTicks = 2;
        Config.neuralMaxModules = 5;
        Config.neuralMaxModuleDataBytes = 4096;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];

        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
        NeuralControlModuleTarget.resetTestSeams();
        NeuralControlModuleTarget.setTickSourceForTest(world -> 0L);
        NeuralHostManager.resetForTest();
        NeuralHostManager.setComputerIdAllocatorForTest(world -> {
            allocationCalls.incrementAndGet();
            return nextComputerId.getAndIncrement();
        });
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
        NeuralControlModuleTarget.resetTestSeams();
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralAuditLog = oldAudit;
        Config.docsEnabled = oldDocs;
        Config.neuralControlEnabled = oldKineticEnabled;
        Config.neuralControlTeleportEnabled = oldKineticTeleport;
        Config.neuralControlExplodeEnabled = oldKineticExplode;
        Config.neuralControlTargetingEnabled = oldKineticTargeting;
        Config.neuralControlMaxActionsPerSecond = oldKineticMaxActions;
        Config.neuralControlActionCooldownTicks = oldKineticCooldown;
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
    }

    @Test
    void mobHostActivatesFromAttachedInterfaceReusesIdentityAndPersistsLabel() {
        World world = world(0);
        EntityPlayer owner = player(ALICE, world);
        EntityLiving mob = mob(world);
        ItemStack stack = attachedStack(mob, ALICE);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));

        NeuralHostManager.scan(Collections.singletonList(owner));

        assertTrue(NeuralHostManager.hasActiveMobHost(mob.getUniqueID()));
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(mob);
        assertNotNull(host);
        assertNotNull(computer);
        assertTrue(host.isActive());
        assertTrue(host.isWorn());
        assertSame(mob, host.getEntity());
        assertEquals(ALICE, host.getOwnerUuid());
        assertEquals("Alice", host.getOwner());
        assertEquals(ALICE.toString(), host.getOwnerId());
        assertEquals(1000, host.getComputerId());
        assertEquals(1000, computer.getID());
        assertEquals(1, allocationCalls.get());
        assertSame(host, NeuralHosts.get(1000));
        assertSame(computer, ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()));
        assertEquals(
            "mob",
            host.getCapabilities()
                .get("host"));
        assertEquals(
            Boolean.TRUE,
            host.getCapabilities()
                .get("computer"));
        assertEquals(
            Boolean.FALSE,
            host.getCapabilities()
                .get("glasses"));
        assertEquals(
            Boolean.TRUE,
            host.getCapabilities()
                .get("modules"));

        ItemStack stored = MobNeuralSlot.get(mob);
        assertNotNull(stored);
        assertEquals(ALICE, NeuralNbt.getOwner(stored));
        assertNotNull(NeuralNbt.getHostId(stored));
        assertEquals(1000, NeuralNbt.getComputerId(stored));
        assertTrue(NeuralNbt.hasInstanceId(stored));
        assertTrue(NeuralNbt.hasSessionId(stored));
        assertEquals(host.getHostUuid(), NeuralNbt.getHostId(stored));

        assertEquals("MobBrain", host.setLabel("  MobBrain  "));
        assertEquals("MobBrain", computer.getLabel());
        assertEquals(
            "MobBrain",
            MobNeuralSlot.get(mob)
                .getTagCompound()
                .getCompoundTag(NeuralNbt.ROOT_TAG)
                .getString(NeuralNbt.LABEL_TAG));

        String saved = MobNeuralSlot.get(mob)
            .getTagCompound()
            .toString();
        NeuralHostManager.scan(Collections.singletonList(owner));
        assertSame(host, NeuralHostManager.getActiveMobHost(mob));
        assertSame(computer, NeuralHostManager.getActiveMobComputer(mob));
        assertEquals(1, allocationCalls.get());
        assertEquals(
            saved,
            MobNeuralSlot.get(mob)
                .getTagCompound()
                .toString());
    }

    @Test
    void ownerAuthorizationRejectsForeignPlayersAndPlayerOnlyPaths() {
        World world = world(0);
        EntityPlayer alice = player(ALICE, world);
        EntityPlayer bob = player(BOB, world);
        EntityLiving mob = mob(world);
        attachedStack(mob, ALICE);
        NeuralHostManager.setPlayerSourceForTest(() -> Arrays.asList(alice, bob));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));

        NeuralHostManager.scan(Arrays.asList(alice, bob));
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(mob);
        assertNotNull(host);
        assertNotNull(computer);

        assertFalse(NeuralHostManager.isAuthorizedOwner(computer, alice));
        assertFalse(NeuralHostManager.isAuthorizedOwner(computer, bob));
        assertTrue(NeuralHostManager.isAuthorizedMobOwner(computer, alice));
        assertFalse(NeuralHostManager.isAuthorizedMobOwner(computer, bob));
        assertFalse(NeuralHostManager.isAuthorizedPacketSender(computer, alice));
        assertFalse(NeuralHostManager.isAuthorizedPacketSender(computer, bob));
        assertNull(NeuralHostManager.activeOwnerFor(computer));
        assertNull(NeuralHostManager.activeWornOwnerForComputer(computer.getID()));
    }

    @Test
    void neuralControlChipActivatesOnMobHostAndResolvesMobTargetForSafeActions() throws Exception {
        Config.neuralControlEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 10;
        NeuralControlModuleDefinition.register();

        World world = world(199);
        EntityPlayer owner = player(ALICE, world);
        EntityLiving mob = mob(world);
        ItemStack neuralControlStack = TestNeuralModuleItems.neuralControlStack();
        NBTTagCompound controlTag = new NBTTagCompound();
        controlTag.setString("marker", "mob-kinetic");
        neuralControlStack.setTagCompound(controlTag);
        ItemStack stack = attachedStack(mob, ALICE);
        assertTrue(NeuralModuleStorage.install(stack, NeuralControlModuleDefinition.ID, neuralControlStack, null));
        assertTrue(MobNeuralSlot.save(mob, stack));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));

        NeuralHostManager.scan(Collections.singletonList(owner));
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        assertNotNull(host);
        assertEquals(Collections.singletonList(NeuralControlModuleDefinition.ID), host.listModules());
        assertTrue(host.hasModule(NeuralControlModuleDefinition.ID));
        ILuaObject handle = host.getModule(NeuralControlModuleDefinition.ID, computer());
        assertNotNull(handle);
        assertEquals(54, handle.getMethodNames().length);

        assertEquals(Boolean.TRUE, callModule(handle, "look", 370.0D, 15.0D));
        assertEquals(10.0F, mob.rotationYaw, 0.001F);
        assertEquals(15.0F, mob.rotationPitch, 0.001F);
        assertEquals(10.0F, mob.rotationYawHead, 0.001F);

        // Cooldown is shared with later advanced/read-only actions.
        assertThrows(LuaException.class, () -> callModule(handle, "walk", 1.0D, 0.0D, 0.0D, 0.5D));
        NeuralControlModuleTarget.setTickSourceForTest(worldTick -> 10L);
        assertEquals(Boolean.TRUE, callModule(handle, "walk", 1.0D, 0.0D, 0.0D, 0.5D));
        assertEquals(0.5D, mob.motionX, 0.0001D);
        Config.neuralControlActionCooldownTicks = 0;
        assertFalse((Boolean) callModule(handle, "isWalking"), "mock default navigator has no path");
        assertEquals(Boolean.TRUE, callModule(handle, "swing"));
        verify(mob).swingItem();
        assertEquals(Boolean.TRUE, callModule(handle, "disableAI"));
        assertEquals(Boolean.TRUE, callModule(handle, "enableAI"));
        when(mob.getHeldItem()).thenReturn(null);
        assertEquals(Boolean.FALSE, callModule(handle, "use", 10.0D));

        // Module NBT on the attached item survives activation and actions unchanged.
        assertEquals(
            "mob-kinetic",
            NeuralModuleStorage.getStack(MobNeuralSlot.get(mob), NeuralControlModuleDefinition.ID)
                .getTagCompound()
                .getString("marker"));

        Config.neuralControlEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(owner));
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        LuaException stale = assertThrows(LuaException.class, () -> callModule(handle, "swing"));
        assertTrue(
            stale.getMessage()
                .contains("no longer active"));
    }

    @Test
    void moduleDataWritesPersistToMobEntityDataAndSlot() throws Exception {
        NeuralModuleRegistry.register(new MobDataModuleDefinition());
        AdapterRegistry.register(new MobDataAdapter());
        World world = world(0);
        EntityPlayer owner = player(ALICE, world);
        EntityLiving mob = mob(world);
        ItemStack stack = attachedStack(mob, ALICE);
        NBTTagCompound initial = new NBTTagCompound();
        initial.setString("value", "initial");
        assertTrue(NeuralModuleStorage.install(stack, "test:mobdata", null, initial));
        assertTrue(MobNeuralSlot.save(mob, stack));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));

        NeuralHostManager.scan(Collections.singletonList(owner));
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        assertNotNull(host);
        ILuaObject handle = host.getModule("test:mobdata", computer());
        assertNotNull(handle);
        assertEquals("initial", callModule(handle, "readData"));

        assertEquals(Boolean.TRUE, callModule(handle, "writeData", "updated"));
        ItemStack stored = MobNeuralSlot.get(mob);
        assertNotNull(stored);
        assertEquals(
            "updated",
            NeuralModuleStorage.getData(stored, "test:mobdata")
                .getString("value"));
        assertEquals("updated", callModule(handle, "readData"));
        assertTrue(
            mob.getEntityData()
                .hasKey(MobNeuralSlot.TAG_HOST, 10));
    }

    @Test
    void duplicateIdentityCopiesDeactivateMobHostUntilRemoved() {
        World world = world(0);
        EntityPlayer owner = player(ALICE, world);
        EntityLiving mob = mob(world);
        attachedStack(mob, ALICE);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));
        NeuralHostManager.scan(Collections.singletonList(owner));
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        assertNotNull(host);

        ItemStack live = MobNeuralSlot.get(mob);
        owner.inventory.mainInventory[0] = live.copy();
        owner.inventory.mainInventory[1] = live.copy();
        NeuralHostManager.scan(Collections.singletonList(owner));

        assertFalse(NeuralHostManager.hasActiveMobHost(mob.getUniqueID()));
        assertFalse(host.isActive());
        assertNull(NeuralHostManager.getActiveMobComputer(mob));
        assertNull(NeuralHosts.get(1000));

        owner.inventory.mainInventory[0] = null;
        owner.inventory.mainInventory[1] = null;
        NeuralHostManager.scan(Collections.singletonList(owner));
        assertTrue(NeuralHostManager.hasActiveMobHost(mob.getUniqueID()));
        assertNotEquals(host, NeuralHostManager.getActiveMobHost(mob));
        assertNotNull(NeuralHostManager.getActiveMobComputer(mob));
    }

    @Test
    void detachRemovesHostClearsSlotAndReturnsExactStackWithoutRuntimeIds() {
        World world = world(0);
        EntityPlayer owner = player(ALICE, world);
        EntityLiving mob = mob(world);
        ItemStack stack = attachedStack(mob, ALICE);
        NBTTagCompound moduleData = new NBTTagCompound();
        moduleData.setString("value", "detach");
        assertTrue(NeuralModuleStorage.install(stack, "test:detach", null, moduleData));
        assertTrue(MobNeuralSlot.save(mob, stack));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));
        NeuralHostManager.scan(Collections.singletonList(owner));

        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(mob);
        assertNotNull(host);
        assertNotNull(computer);
        assertTrue(NeuralNbt.hasInstanceId(MobNeuralSlot.get(mob)));

        ItemStack returned = NeuralHostManager.detachMobHost(mob);
        assertNotNull(returned);
        assertEquals(1, returned.stackSize);
        assertSame(TestNeuralInterfaceItems.ITEM, returned.getItem());
        assertEquals(ALICE, NeuralNbt.getOwner(returned));
        assertEquals(1000, NeuralNbt.getComputerId(returned));
        assertNotNull(NeuralNbt.getHostId(returned));
        assertFalse(NeuralNbt.hasInstanceId(returned));
        assertFalse(NeuralNbt.hasSessionId(returned));
        assertEquals(
            "detach",
            NeuralModuleStorage.getData(returned, "test:detach")
                .getString("value"));
        assertFalse(MobNeuralSlot.has(mob));
        assertFalse(NeuralHostManager.hasActiveMobHost(mob.getUniqueID()));
        assertFalse(host.isActive());
        assertNull(NeuralHostManager.getActiveMobComputer(mob));
        assertNull(NeuralHosts.get(1000));
        assertNull(ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()));
        assertNull(NeuralHostManager.detachMobHost(mob));
    }

    @Test
    void removalDeathLogoutWorldUnloadAndConfigDisableCleanupRuntimeState() {
        World world = world(0);
        World world1 = world(1);
        EntityPlayer owner = player(ALICE, world);

        // Slot removal.
        EntityLiving removed = mob(world);
        attachedStack(removed, ALICE);
        activate(owner, removed);
        MobNeuralHost removedHost = NeuralHostManager.getActiveMobHost(removed);
        NeuralComputer removedComputer = NeuralHostManager.getActiveMobComputer(removed);
        MobNeuralSlot.clear(removed);
        scan(owner, removed);
        assertFalse(NeuralHostManager.hasActiveMobHost(removed.getUniqueID()));
        assertFalse(removedHost.isActive());
        assertNull(NeuralHostManager.getActiveMobComputer(removed));
        assertNull(NeuralHosts.get(removedComputer.getID()));

        // Death keeps the slot for drops but clears runtime ids and removes live computer/host.
        EntityLiving dead = mob(world);
        attachedStack(dead, ALICE);
        activate(owner, dead);
        MobNeuralHost deadHost = NeuralHostManager.getActiveMobHost(dead);
        NeuralComputer deadComputer = NeuralHostManager.getActiveMobComputer(dead);
        dead.isDead = true;
        scan(owner, dead);
        assertFalse(NeuralHostManager.hasActiveMobHost(dead.getUniqueID()));
        assertFalse(deadHost.isActive());
        assertNull(NeuralHostManager.getActiveMobComputer(dead));
        assertNull(NeuralHosts.get(deadComputer.getID()));
        assertTrue(MobNeuralSlot.has(dead));
        assertFalse(NeuralNbt.hasInstanceId(MobNeuralSlot.get(dead)));
        assertFalse(NeuralNbt.hasSessionId(MobNeuralSlot.get(dead)));
        assertEquals(deadComputer.getID(), NeuralNbt.getComputerId(MobNeuralSlot.get(dead)));

        // Logout (owner offline) deactivates and clears runtime ids; online rescan reactivates fresh host.
        EntityLiving loggedOut = mob(world);
        attachedStack(loggedOut, ALICE);
        activate(owner, loggedOut);
        MobNeuralHost logoutHost = NeuralHostManager.getActiveMobHost(loggedOut);
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(loggedOut));
        NeuralHostManager.scan(Collections.<EntityPlayer>emptyList());
        assertFalse(NeuralHostManager.hasActiveMobHost(loggedOut.getUniqueID()));
        assertFalse(logoutHost.isActive());
        assertFalse(NeuralNbt.hasInstanceId(MobNeuralSlot.get(loggedOut)));
        scan(owner, loggedOut);
        assertTrue(NeuralHostManager.hasActiveMobHost(loggedOut.getUniqueID()));
        assertNotEquals(logoutHost, NeuralHostManager.getActiveMobHost(loggedOut));

        // Dimension change replaces live host/computer with a fresh instance under the same persistent id.
        EntityLiving dimensionMob = mob(world);
        attachedStack(dimensionMob, ALICE);
        activate(owner, dimensionMob);
        MobNeuralHost oldHost = NeuralHostManager.getActiveMobHost(dimensionMob);
        NeuralComputer oldComputer = NeuralHostManager.getActiveMobComputer(dimensionMob);
        dimensionMob.worldObj = world1;
        scan(owner, dimensionMob);
        assertFalse(oldHost.isActive());
        assertNull(ComputerCraft.serverComputerRegistry.get(oldComputer.getInstanceID()));
        MobNeuralHost newHost = NeuralHostManager.getActiveMobHost(dimensionMob);
        NeuralComputer newComputer = NeuralHostManager.getActiveMobComputer(dimensionMob);
        assertNotNull(newHost);
        assertNotNull(newComputer);
        assertNotEquals(oldHost, newHost);
        assertSame(world1, newComputer.getWorld());
        assertEquals(oldComputer.getID(), newComputer.getID());
        assertNotEquals(oldComputer.getInstanceID(), newComputer.getInstanceID());

        // World unload deactivates and clears runtime ids; rescan reactivates.
        EntityLiving unloaded = mob(world);
        attachedStack(unloaded, ALICE);
        activate(owner, unloaded);
        MobNeuralHost unloadedHost = NeuralHostManager.getActiveMobHost(unloaded);
        NeuralComputer unloadedComputer = NeuralHostManager.getActiveMobComputer(unloaded);
        NeuralHostManager.onWorldUnload(world);
        assertFalse(NeuralHostManager.hasActiveMobHost(unloaded.getUniqueID()));
        assertFalse(unloadedHost.isActive());
        assertNull(ComputerCraft.serverComputerRegistry.get(unloadedComputer.getInstanceID()));
        assertFalse(NeuralNbt.hasInstanceId(MobNeuralSlot.get(unloaded)));
        assertFalse(NeuralNbt.hasSessionId(MobNeuralSlot.get(unloaded)));
        scan(owner, unloaded);
        assertTrue(NeuralHostManager.hasActiveMobHost(unloaded.getUniqueID()));

        // Config disable deactivates all live mob hosts.
        EntityLiving disabled = mob(world);
        attachedStack(disabled, ALICE);
        activate(owner, disabled);
        MobNeuralHost disabledHost = NeuralHostManager.getActiveMobHost(disabled);
        Config.neuralEnabled = false;
        scan(owner, disabled);
        assertFalse(NeuralHostManager.hasActiveMobHost(disabled.getUniqueID()));
        assertFalse(disabledHost.isActive());
        assertNull(NeuralHosts.get(1000));
        Config.neuralEnabled = true;
        scan(owner, disabled);
        assertTrue(NeuralHostManager.hasActiveMobHost(disabled.getUniqueID()));
    }

    @Test
    void invalidatedMobKineticTransientStateRestoresOnConfigDisableAndEnableAI() throws Exception {
        Config.neuralControlEnabled = true;
        Config.neuralControlTargetingEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        NeuralControlModuleDefinition.register();
        World world = world(0);
        EntityPlayer owner = player(ALICE, world);
        EntityLiving mob = mob(world);
        ItemStack stack = attachedStack(mob, ALICE);
        assertTrue(
            NeuralModuleStorage
                .install(stack, NeuralControlModuleDefinition.ID, TestNeuralModuleItems.neuralControlStack(), null));
        assertTrue(MobNeuralSlot.save(mob, stack));
        activate(owner, mob);

        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        ILuaObject handle = host.getModule(NeuralControlModuleDefinition.ID, computer());
        assertNotNull(handle);
        assertEquals(Boolean.TRUE, callModule(handle, "disableAI"));
        assertEquals(Boolean.TRUE, callModule(handle, "toggleJumping"));
        assertEquals(Boolean.TRUE, callModule(handle, "setTurnAngle", 90.0D));
        assertEquals(90.0F, mob.rotationYaw, 0.001F);
        assertEquals(Boolean.TRUE, callModule(handle, "enableAI"));
        verify(mob, org.mockito.Mockito.atLeastOnce()).setJumping(false);
        assertThrows(LuaException.class, () -> callModule(handle, "toggleJumping", 1.0D));

        // Disable kinetic: handle invalidates and transient state restored through manager lifecycle.
        assertEquals(Boolean.TRUE, callModule(handle, "toggleJumping"));
        Config.neuralControlEnabled = false;
        scan(owner, mob);
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        assertThrows(LuaException.class, () -> callModule(handle, "toggleJumping"));
        verify(mob, org.mockito.Mockito.atLeastOnce()).setJumping(false);
    }

    @Test
    void attachedCreeperExplodeDetachesDropsExactInterfaceAndClearsSlot() throws Exception {
        Config.neuralControlEnabled = true;
        Config.neuralControlExplodeEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        NeuralControlModuleDefinition.register();
        World world = world(0);
        EntityPlayer owner = player(ALICE, world);
        net.minecraft.entity.monster.EntityCreeper creeper = creeper(world);
        ItemStack stack = attachedStack(creeper, ALICE);
        assertTrue(
            NeuralModuleStorage
                .install(stack, NeuralControlModuleDefinition.ID, TestNeuralModuleItems.neuralControlStack(), null));
        assertTrue(MobNeuralSlot.save(creeper, stack));
        activate(owner, creeper);

        MobNeuralHost host = NeuralHostManager.getActiveMobHost(creeper);
        ILuaObject handle = host.getModule(NeuralControlModuleDefinition.ID, computer());
        assertNotNull(handle);
        assertEquals(Boolean.TRUE, callModule(handle, "explode"));
        assertFalse(MobNeuralSlot.has(creeper));
        assertFalse(NeuralHostManager.hasActiveMobHost(creeper.getUniqueID()));
        verify(world).createExplosion(any(), anyDouble(), anyDouble(), anyDouble(), anyFloat(), anyBoolean());
        org.mockito.ArgumentCaptor<net.minecraft.entity.Entity> spawned = org.mockito.ArgumentCaptor
            .forClass(net.minecraft.entity.Entity.class);
        verify(world).spawnEntityInWorld(spawned.capture());
        assertTrue(spawned.getValue() instanceof net.minecraft.entity.item.EntityItem);
        ItemStack dropped = ((net.minecraft.entity.item.EntityItem) spawned.getValue()).getEntityItem();
        assertNotNull(dropped);
        assertEquals(ALICE, NeuralNbt.getOwner(dropped));
        assertEquals(1000, NeuralNbt.getComputerId(dropped));
        assertFalse(NeuralNbt.hasInstanceId(dropped));
        assertFalse(NeuralNbt.hasSessionId(dropped));
    }

    @Test
    void teleportUsesMobSetPositionWhenConfigEnabled() throws Exception {
        Config.neuralControlEnabled = true;
        Config.neuralControlTeleportEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        NeuralControlModuleDefinition.register();
        World world = world(0);
        when(world.blockExists(anyInt(), anyInt(), anyInt())).thenReturn(true);
        EntityPlayer owner = player(ALICE, world);
        EntityLiving mob = mob(world);
        mob.worldObj = world;
        mob.posX = 4.0D;
        mob.posY = 64.0D;
        mob.posZ = 4.0D;
        ItemStack stack = attachedStack(mob, ALICE);
        assertTrue(
            NeuralModuleStorage
                .install(stack, NeuralControlModuleDefinition.ID, TestNeuralModuleItems.neuralControlStack(), null));
        assertTrue(MobNeuralSlot.save(mob, stack));
        activate(owner, mob);

        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        ILuaObject handle = host.getModule(NeuralControlModuleDefinition.ID, computer());
        assertNotNull(handle);
        assertEquals(Boolean.TRUE, callModule(handle, "teleport", 1.0D, 0.0D, 1.0D));
        verify(mob).setPosition(5.0D, 64.0D, 5.0D);
    }

    private void activate(EntityPlayer owner, EntityLiving mob) {
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));
        NeuralHostManager.scan(Collections.singletonList(owner));
        assertTrue(NeuralHostManager.hasActiveMobHost(mob.getUniqueID()));
    }

    private void scan(EntityPlayer owner, EntityLiving mob) {
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));
        NeuralHostManager.scan(Collections.singletonList(owner));
    }

    private static ItemStack attachedStack(EntityLiving mob, UUID owner) {
        ItemStack stack = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stack, owner);
        NeuralNbt.setOwnerName(stack, "Alice");
        assertTrue(MobNeuralSlot.save(mob, stack));
        return stack;
    }

    private static EntityLiving mob(World world) {
        EntityLiving mob = mock(EntityLiving.class);
        mob.worldObj = world;
        mob.isDead = false;
        when(mob.getEntityData()).thenReturn(new NBTTagCompound());
        when(mob.getUniqueID()).thenReturn(UUID.randomUUID());
        when(mob.getCommandSenderName()).thenReturn("Pig");
        when(mob.isEntityAlive()).thenReturn(true);
        when(mob.getEntityId()).thenReturn(12);
        return mob;
    }

    private static net.minecraft.entity.monster.EntityCreeper creeper(World world) {
        net.minecraft.entity.monster.EntityCreeper creeper = mock(net.minecraft.entity.monster.EntityCreeper.class);
        creeper.worldObj = world;
        creeper.isDead = false;
        when(creeper.getEntityData()).thenReturn(new NBTTagCompound());
        when(creeper.getUniqueID()).thenReturn(UUID.randomUUID());
        when(creeper.getCommandSenderName()).thenReturn("Creeper");
        when(creeper.isEntityAlive()).thenReturn(true);
        when(creeper.getEntityId()).thenReturn(13);
        return creeper;
    }

    private static EntityPlayer player(UUID uuid, World world) {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getHeldItem()).thenReturn(null);
        player.worldObj = world;
        player.inventory = mock(InventoryPlayer.class);
        player.inventory.mainInventory = new ItemStack[36];
        player.inventory.armorInventory = new ItemStack[4];
        player.inventory.currentItem = 0;
        player.isDead = false;
        return player;
    }

    private static World world(int dimension) {
        World world = mock(World.class);
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = dimension;
        try {
            Field field = World.class.getDeclaredField("provider");
            field.setAccessible(true);
            field.set(world, provider);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not set test world provider", e);
        }
        world.loadedEntityList = new ArrayList<>();
        world.playerEntities = new ArrayList<>();
        when(world.getTotalWorldTime()).thenReturn(0L);
        return world;
    }

    private static IComputerAccess computer() {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(1000);
        return computer;
    }

    private static Object callModule(ILuaObject object, String method, Object... args) throws Exception {
        List<String> names = Arrays.asList(object.getMethodNames());
        int index = names.indexOf(method);
        assertTrue(index >= 0, "missing method " + method);
        Object result = object.callMethodResult(null, index, args);
        if (result instanceof Object[]) {
            Object[] values = (Object[]) result;
            return values.length == 0 ? null : values[0];
        }
        return result;
    }

    private static final class MobDataModuleDefinition implements NeuralModuleDefinition {

        @Override
        public String getId() {
            return "test:mobdata";
        }

        @Override
        public Object createTarget(NeuralModuleContext context) {
            return new MobDataTarget(context);
        }
    }

    private static final class MobDataTarget {

        private final NeuralModuleContext context;

        private MobDataTarget(NeuralModuleContext context) {
            this.context = context;
        }
    }

    public static final class MobDataAdapter implements IPeripheralAdapter {

        @Override
        public String getSourceId() {
            return "fuzziperipherals_mobdata_test";
        }

        @Override
        public Class<?> getTargetClass() {
            return MobDataTarget.class;
        }

        @ScriptCallable(name = "readData", description = "Read data.", returnTypes = { ReturnType.STRING })
        public String readData(MobDataTarget target) {
            NBTTagCompound data = target.context.getData();
            return data == null ? null : data.getString("value");
        }

        @ScriptCallable(name = "writeData", description = "Write data.", returnTypes = { ReturnType.BOOLEAN })
        public boolean writeData(MobDataTarget target, @Arg(name = "value", description = "Value.") String value) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("value", value);
            return target.context.setData(data);
        }
    }
}
