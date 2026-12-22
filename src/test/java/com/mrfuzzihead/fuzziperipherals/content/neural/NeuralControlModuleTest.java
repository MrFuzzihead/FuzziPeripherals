package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.MethodComposer;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralControlFeedbackMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralControlModuleTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final String TEST_MODULE_ID = "fuzziperipherals:test_stored";

    private final AtomicInteger nextComputerId = new AtomicInteger(1000);
    private final AtomicLong clock = new AtomicLong();
    private final TestSlot slot = new TestSlot();

    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldDocs;
    private boolean oldKineticEnabled;
    private int oldMaxActions;
    private int oldCooldown;
    private int oldLookPitch;
    private float oldLaunchPower;
    private float oldWalkRange;
    private float oldWalkSpeed;
    private int oldUseDuration;
    private int oldMaxModules;
    private int oldMaxDataBytes;
    private boolean oldTeleportEnabled;
    private float oldTeleportRange;
    private boolean oldExplodeEnabled;
    private boolean oldShootEnabled;
    private float oldShootMaxPotency;
    private boolean oldPropelEnabled;
    private float oldPropelMax;
    private boolean oldTargetingEnabled;
    private float oldTargetRange;
    private boolean oldSwingAttackEnabled;
    private boolean oldUseWorldInteractionEnabled;
    private String[] oldAllowlist;
    private String[] oldDenylist;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldDocs = Config.docsEnabled;
        oldKineticEnabled = Config.neuralControlEnabled;
        oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        oldCooldown = Config.neuralControlActionCooldownTicks;
        oldLookPitch = Config.neuralControlLookMaxPitch;
        oldLaunchPower = Config.neuralControlLaunchMaxPower;
        oldWalkRange = Config.neuralControlWalkRange;
        oldWalkSpeed = Config.neuralControlWalkMaxSpeed;
        oldUseDuration = Config.neuralControlUseMaxDuration;
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        oldTeleportEnabled = Config.neuralControlTeleportEnabled;
        oldTeleportRange = Config.neuralControlTeleportRange;
        oldExplodeEnabled = Config.neuralControlExplodeEnabled;
        oldShootEnabled = Config.neuralControlShootEnabled;
        oldShootMaxPotency = Config.neuralControlShootMaxPotency;
        oldPropelEnabled = Config.neuralControlPropelEnabled;
        oldPropelMax = Config.neuralControlPropelMax;
        oldTargetingEnabled = Config.neuralControlTargetingEnabled;
        oldTargetRange = Config.neuralControlTargetRange;
        oldSwingAttackEnabled = Config.neuralControlSwingAttackEnabled;
        oldUseWorldInteractionEnabled = Config.neuralControlUseWorldInteractionEnabled;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;

        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.docsEnabled = false;
        Config.neuralControlEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 4;
        Config.neuralControlActionCooldownTicks = 2;
        Config.neuralControlLookMaxPitch = 90;
        Config.neuralControlLaunchMaxPower = 1.0F;
        Config.neuralControlWalkRange = 8.0F;
        Config.neuralControlWalkMaxSpeed = 1.0F;
        Config.neuralControlUseMaxDuration = 200;
        Config.neuralMaxModules = 5;
        Config.neuralMaxModuleDataBytes = 4096;
        Config.neuralControlTeleportEnabled = false;
        Config.neuralControlTeleportRange = 8.0F;
        Config.neuralControlExplodeEnabled = false;
        Config.neuralControlShootEnabled = false;
        Config.neuralControlShootMaxPotency = 1.0F;
        Config.neuralControlPropelEnabled = false;
        Config.neuralControlPropelMax = 2.0F;
        Config.neuralControlTargetingEnabled = false;
        Config.neuralControlTargetRange = 32.0F;
        Config.neuralControlSwingAttackEnabled = false;
        Config.neuralControlUseWorldInteractionEnabled = false;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];

        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
        NeuralControlModuleDefinition.register();
        NeuralControlModuleTarget.resetTestSeams();
        NeuralControlModuleTarget.setTickSourceForTest(world -> clock.get());

        NeuralHostManager.resetForTest();
        NeuralSlots.setActive(slot);
        NeuralHostManager.setComputerIdAllocatorForTest(world -> nextComputerId.getAndIncrement());
    }

    @AfterEach
    void tearDown() {
        NeuralControlModuleTarget.resetTestSeams();
        NeuralHostManager.resetForTest();
        NeuralModuleRegistry.reset();
        AdapterRegistry.clear();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
        slot.setStack(null);
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.docsEnabled = oldDocs;
        Config.neuralControlEnabled = oldKineticEnabled;
        Config.neuralControlMaxActionsPerSecond = oldMaxActions;
        Config.neuralControlActionCooldownTicks = oldCooldown;
        Config.neuralControlLookMaxPitch = oldLookPitch;
        Config.neuralControlLaunchMaxPower = oldLaunchPower;
        Config.neuralControlWalkRange = oldWalkRange;
        Config.neuralControlWalkMaxSpeed = oldWalkSpeed;
        Config.neuralControlUseMaxDuration = oldUseDuration;
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
        Config.neuralControlTeleportEnabled = oldTeleportEnabled;
        Config.neuralControlTeleportRange = oldTeleportRange;
        Config.neuralControlExplodeEnabled = oldExplodeEnabled;
        Config.neuralControlShootEnabled = oldShootEnabled;
        Config.neuralControlShootMaxPotency = oldShootMaxPotency;
        Config.neuralControlPropelEnabled = oldPropelEnabled;
        Config.neuralControlPropelMax = oldPropelMax;
        Config.neuralControlTargetingEnabled = oldTargetingEnabled;
        Config.neuralControlTargetRange = oldTargetRange;
        Config.neuralControlSwingAttackEnabled = oldSwingAttackEnabled;
        Config.neuralControlUseWorldInteractionEnabled = oldUseWorldInteractionEnabled;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
    }

    @Test
    void physicalRegistrationIsIdempotentAndRequiresInstalledKineticItem() {
        NeuralControlModuleDefinition.register();
        NeuralControlModuleDefinition.register();
        assertEquals(1, NeuralModuleRegistry.size());
        assertTrue(AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID));
        assertFalse(
            NeuralModuleRegistry.get(NeuralControlModuleDefinition.ID)
                .isBuiltIn());
        assertFalse(new NeuralModuleDefinition() {

            @Override
            public String getId() {
                return "test:default_not_builtin";
            }

            @Override
            public Object createTarget(NeuralModuleContext context) {
                return new Object();
            }
        }.isBuiltIn());

        Config.neuralControlEnabled = true;
        World world = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world);
        ItemStack stack = bareNeuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertNotNull(host);
        assertTrue(
            host.listModules()
                .isEmpty());
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        assertNull(host.getModule(NeuralControlModuleDefinition.ID, computer(1000)));
        assertEquals(Collections.emptyList(), NeuralModuleStorage.listModules(stack));
        assertFalse(NeuralModuleStorage.hasModule(stack, NeuralControlModuleDefinition.ID));

        // A stored entry whose stack is not the Neural Control Chip item is inert and rejected by the definition.
        ItemStack wrongStack = TestNeuralModuleItems.peripheralBayStack();
        assertTrue(NeuralModuleStorage.install(stack, NeuralControlModuleDefinition.ID, wrongStack, null));
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        assertNull(host.getModule(NeuralControlModuleDefinition.ID, computer(1000)));
        assertTrue(NeuralModuleStorage.hasModule(stack, NeuralControlModuleDefinition.ID));

        Config.neuralControlEnabled = false;
        assertTrue(NeuralModuleStorage.remove(stack, NeuralControlModuleDefinition.ID));
        assertTrue(NeuralModuleStorage.install(stack, NeuralControlModuleDefinition.ID, physicalKineticStack(), null));
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        assertNull(host.getModule(NeuralControlModuleDefinition.ID, computer(1000)));
    }

    @Test
    void physicalKineticActivatesFromStoredStackAndPreservesOrderAndNbt() {
        installStoredTestModule();
        World world = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world);
        ItemStack stack = bareNeuralStack();
        slot.setStack(stack);
        assertTrue(NeuralModuleStorage.install(stack, TEST_MODULE_ID, null, null));
        assertTrue(NeuralModuleStorage.install(stack, NeuralControlModuleDefinition.ID, physicalKineticStack(), null));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertEquals(Arrays.asList(TEST_MODULE_ID, NeuralControlModuleDefinition.ID), host.listModules());
        assertTrue(host.hasModule(NeuralControlModuleDefinition.ID));
        ILuaObject handle = host.getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(handle);
        assertEquals(
            Arrays.asList(
                "attack",
                "damage",
                "dig",
                "disableAI",
                "dismount",
                "enableAI",
                "endLove",
                "explode",
                "extinguish",
                "follow",
                "getAttackTarget",
                "getEquipment",
                "getHealth",
                "getLook",
                "getPosition",
                "getVehicle",
                "getVelocity",
                "grow",
                "guard",
                "heal",
                "ignite",
                "isAIEnabled",
                "isAlive",
                "isBurning",
                "isInWater",
                "isOnGround",
                "isWalking",
                "jump",
                "launch",
                "look",
                "lookAt",
                "love",
                "mount",
                "propel",
                "setAngry",
                "setAttackTarget",
                "setBaby",
                "setMovementTarget",
                "setPersistent",
                "setPowered",
                "setTarget",
                "setTurnAngle",
                "shear",
                "shoot",
                "sit",
                "sneak",
                "sprint",
                "stop",
                "stopDigging",
                "swing",
                "teleport",
                "toggleJumping",
                "use",
                "walk"),
            Arrays.asList(handle.getMethodNames()));
        assertEquals(
            Arrays.asList(TEST_MODULE_ID, NeuralControlModuleDefinition.ID),
            NeuralModuleStorage.listModules(stack),
            "physical kinetic remains stored in item NBT");
        assertTrue(
            NeuralModuleItems.matchesModule(
                NeuralModuleStorage.getStack(stack, NeuralControlModuleDefinition.ID),
                NeuralControlModuleDefinition.ID));
        String nbtBefore = stack.getTagCompound()
            .toString();
        clearInvocations(alice.inventory);

        NeuralHostManager.scan(Collections.singletonList(alice));

        assertEquals(
            nbtBefore,
            stack.getTagCompound()
                .toString());
        verify(alice.inventory, never()).markDirty();
        assertEquals(handle, host.getModule(NeuralControlModuleDefinition.ID, computer(1000)));
        assertEquals(Arrays.asList(TEST_MODULE_ID, NeuralControlModuleDefinition.ID), host.listModules());
    }

    @Test
    void allowlistDenylistAndLiveConfigToggleActivateAndInvalidateThroughK0() throws Exception {
        World world = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        ILuaObject handle = host.getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(handle);
        String nbtBefore = stack.getTagCompound()
            .toString();
        clearInvocations(alice.inventory);

        Config.neuralModuleDenylist = new String[] { NeuralControlModuleDefinition.ID };
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        assertNull(host.getModule(NeuralControlModuleDefinition.ID, computer(1000)));
        LuaException stale = assertThrows(LuaException.class, () -> call(handle, "swing"));
        assertTrue(
            stale.getMessage()
                .contains("no longer active"));
        assertEquals(
            nbtBefore,
            stack.getTagCompound()
                .toString());
        verify(alice.inventory, never()).markDirty();

        Config.neuralModuleDenylist = new String[] { "fuzziperipherals:other" };
        Config.neuralModuleAllowlist = new String[] { "fuzziperipherals:other" };
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));

        Config.neuralModuleAllowlist = new String[] { NeuralControlModuleDefinition.ID };
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject allowedHandle = host.getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(allowedHandle);
        assertNotEquals(handle, allowedHandle);

        Config.neuralModuleAllowlist = new String[0];
        Config.neuralControlEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        assertNull(host.getModule(NeuralControlModuleDefinition.ID, computer(1000)));
        assertThrows(LuaException.class, () -> call(allowedHandle, "swing"));
        assertTrue(alice.inventory != null);

        Config.neuralControlEnabled = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject reenabled = host.getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(reenabled);
        assertNotEquals(allowedHandle, reenabled);
        assertEquals(Boolean.TRUE, call(reenabled, "swing"));
        assertEquals(
            nbtBefore,
            stack.getTagCompound()
                .toString());
        verify(alice.inventory, never()).markDirty();

        assertTrue(NeuralModuleRegistry.unregister(NeuralControlModuleDefinition.ID));
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(host.hasModule(NeuralControlModuleDefinition.ID));
        assertThrows(LuaException.class, () -> call(reenabled, "swing"));
        NeuralModuleRegistry.register(new NeuralControlModuleDefinition());
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertNotNull(host.getModule(NeuralControlModuleDefinition.ID, computer(1000)));
    }

    @Test
    void activeWornOwnerInvokesSafeActionsImplicitlyWithNoAttachMethod() throws Exception {
        World world = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        ILuaObject kinetic = host.getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(kinetic);
        List<String> methods = Arrays.asList(kinetic.getMethodNames());
        assertEquals(
            Arrays.asList(
                "attack",
                "damage",
                "dig",
                "disableAI",
                "dismount",
                "enableAI",
                "endLove",
                "explode",
                "extinguish",
                "follow",
                "getAttackTarget",
                "getEquipment",
                "getHealth",
                "getLook",
                "getPosition",
                "getVehicle",
                "getVelocity",
                "grow",
                "guard",
                "heal",
                "ignite",
                "isAIEnabled",
                "isAlive",
                "isBurning",
                "isInWater",
                "isOnGround",
                "isWalking",
                "jump",
                "launch",
                "look",
                "lookAt",
                "love",
                "mount",
                "propel",
                "setAngry",
                "setAttackTarget",
                "setBaby",
                "setMovementTarget",
                "setPersistent",
                "setPowered",
                "setTarget",
                "setTurnAngle",
                "shear",
                "shoot",
                "sit",
                "sneak",
                "sprint",
                "stop",
                "stopDigging",
                "swing",
                "teleport",
                "toggleJumping",
                "use",
                "walk"),
            methods);
        assertFalse(methods.contains("attach"));
        assertFalse(methods.contains("release"));

        assertEquals(Boolean.TRUE, call(kinetic, "look", 370.0D, 15.0D));
        assertEquals(10.0F, alice.rotationYaw, 0.001F);
        assertEquals(15.0F, alice.rotationPitch, 0.001F);
        clock.set(2);
        assertEquals(Boolean.TRUE, call(kinetic, "swing"));
        verify(alice).swingItem();
    }

    @Test
    void unauthorizedInactiveAndInvalidStatesRejectWithoutEffect() throws Exception {
        World world = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world);
        TestContext context = newContext(world, ALICE);
        NeuralControlModuleTarget target = newTarget(context);
        AtomicInteger resolvedId = new AtomicInteger(-1);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> {
            resolvedId.set(id);
            return alice;
        });

        assertEquals(Boolean.TRUE, target.look(10.0D, 0.0D));
        assertEquals(1000, resolvedId.get());

        NeuralControlModuleTarget.setWearerResolverForTest(id -> null);
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));
        assertEquals(10.0F, alice.rotationYaw, 0.001F);

        NeuralControlModuleTarget.setWearerResolverForTest(id -> playerMP(BOB, world));
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));
        assertEquals(10.0F, alice.rotationYaw, 0.001F);

        EntityPlayerMP dead = playerMP(ALICE, world);
        dead.isDead = true;
        NeuralControlModuleTarget.setWearerResolverForTest(id -> dead);
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));

        EntityPlayerMP wrongWorld = playerMP(ALICE, world(1));
        NeuralControlModuleTarget.setWearerResolverForTest(id -> wrongWorld);
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));

        NeuralControlModuleTarget.setWearerResolverForTest(id -> alice);
        Config.neuralControlEnabled = false;
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));
        assertEquals(10.0F, alice.rotationYaw, 0.001F);
        Config.neuralControlEnabled = true;

        context.active = false;
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));
        context.active = true;

        context.ownerId = BOB.toString();
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));
        context.ownerId = null;
        assertThrows(LuaException.class, () -> target.look(20.0D, 0.0D));
        context.ownerId = ALICE.toString();

        TestContext nonPlayerHost = newContext(world, ALICE);
        nonPlayerHost.hostOverride = mock(NeuralHost.class);
        NeuralControlModuleTarget nonPlayerTarget = newTarget(nonPlayerHost);
        assertThrows(LuaException.class, () -> nonPlayerTarget.look(20.0D, 0.0D));
    }

    @Test
    void lookNormalizesYawValidatesPitchAndSyncsClientOrFallsBack() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        wearer.posX = 4.5D;
        wearer.posY = 64.0D;
        wearer.posZ = -2.5D;
        NetHandlerPlayServer handler = mock(NetHandlerPlayServer.class);
        wearer.playerNetServerHandler = handler;
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);

        assertEquals(Boolean.TRUE, target.look(180.0D, 30.0D));
        assertEquals(-180.0F, wearer.rotationYaw, 0.001F);
        assertEquals(30.0F, wearer.rotationPitch, 0.001F);
        verify(handler).setPlayerLocation(4.5D, 64.0D, -2.5D, -180.0F, 30.0F);
        assertEquals(4.5D, wearer.posX, 0.0D);
        assertEquals(64.0D, wearer.posY, 0.0D);
        assertEquals(-2.5D, wearer.posZ, 0.0D);

        clock.set(2);
        assertEquals(Boolean.TRUE, target.look(-181.0D, -90.0D));
        assertEquals(179.0F, wearer.rotationYaw, 0.001F);
        assertEquals(-90.0F, wearer.rotationPitch, 0.001F);

        clock.set(4);
        assertEquals(Boolean.TRUE, target.look(540.0D, 90.0D));
        assertEquals(-180.0F, wearer.rotationYaw, 0.001F);

        clock.set(6);
        assertThrows(LuaException.class, () -> target.look(0.0D, 90.1D));
        assertThrows(LuaException.class, () -> target.look(0.0D, -90.1D));
        assertThrows(LuaException.class, () -> target.look(Double.NaN, 0.0D));
        assertThrows(LuaException.class, () -> target.look(0.0D, Double.POSITIVE_INFINITY));
        assertThrows(LuaException.class, () -> target.look(Double.NEGATIVE_INFINITY, 0.0D));
        assertEquals(-180.0F, wearer.rotationYaw, 0.001F);

        Config.neuralControlLookMaxPitch = 45;
        assertThrows(LuaException.class, () -> target.look(0.0D, 46.0D));
        assertThrows(LuaException.class, () -> target.look(0.0D, -46.0D));
        assertEquals(Boolean.TRUE, target.look(0.0D, 45.0D));

        EntityPlayerMP noHandler = playerMP(ALICE, world);
        noHandler.playerNetServerHandler = null;
        NeuralControlModuleTarget fallback = targetWithWearer(world, noHandler);
        assertEquals(Boolean.TRUE, fallback.look(45.0D, 10.0D));
        assertEquals(45.0F, noHandler.rotationYaw, 0.001F);
        assertEquals(10.0F, noHandler.rotationPitch, 0.001F);
    }

    @Test
    void launchValidatesBoundsAppliesDirectionVelocityAndFallReset() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlMaxActionsPerSecond = 20;

        assertEquals(Boolean.TRUE, target.launch(0.0D, 0.0D, 1.0D));
        assertEquals(0.0D, wearer.motionX, 0.0001D);
        assertEquals(0.0D, wearer.motionY, 0.0001D);
        assertEquals(1.0D, wearer.motionZ, 0.0001D);
        assertTrue(wearer.velocityChanged);
        assertEquals(0.0F, wearer.fallDistance, 0.0F);

        wearer.motionX = 0.0D;
        wearer.motionY = 0.0D;
        wearer.motionZ = 0.0D;
        wearer.fallDistance = 5.0F;
        assertEquals(Boolean.TRUE, target.launch(0.0D, -90.0D, 1.0D));
        assertEquals(0.0D, wearer.motionX, 0.0001D);
        assertEquals(0.5D, wearer.motionY, 0.0001D);
        assertEquals(0.0D, wearer.motionZ, 0.0001D);
        assertEquals(0.0F, wearer.fallDistance, 0.0F);

        wearer.motionX = 0.0D;
        wearer.motionY = 0.0D;
        wearer.motionZ = 0.0D;
        wearer.fallDistance = 5.0F;
        assertEquals(Boolean.TRUE, target.launch(0.0D, 90.0D, 1.0D));
        assertEquals(-0.5D, wearer.motionY, 0.0001D);
        assertEquals(5.0F, wearer.fallDistance, 0.0F);

        wearer.motionX = 0.0D;
        wearer.motionY = 0.0D;
        wearer.motionZ = 0.0D;
        wearer.fallDistance = 3.0F;
        assertEquals(Boolean.TRUE, target.launch(90.0D, 0.0D, 0.5D));
        assertEquals(-0.5D, wearer.motionX, 0.0001D);
        assertEquals(0.0D, wearer.motionZ, 0.0001D);
        assertEquals(Boolean.TRUE, target.launch(0.0D, 0.0D, 0.0D));
        assertTrue(wearer.velocityChanged);
        assertEquals(3.0F, wearer.fallDistance, 0.0F);

        double motionX = wearer.motionX;
        double motionY = wearer.motionY;
        double motionZ = wearer.motionZ;
        assertThrows(LuaException.class, () -> target.launch(0.0D, 0.0D, -0.01D));
        assertThrows(LuaException.class, () -> target.launch(0.0D, 0.0D, 1.01D));
        assertThrows(LuaException.class, () -> target.launch(0.0D, 91.0D, 1.0D));
        assertThrows(LuaException.class, () -> target.launch(Double.NaN, 0.0D, 1.0D));
        assertThrows(LuaException.class, () -> target.launch(0.0D, Double.POSITIVE_INFINITY, 1.0D));
        assertThrows(LuaException.class, () -> target.launch(0.0D, 0.0D, Double.NEGATIVE_INFINITY));
        assertEquals(motionX, wearer.motionX, 0.0D);
        assertEquals(motionY, wearer.motionY, 0.0D);
        assertEquals(motionZ, wearer.motionZ, 0.0D);
    }

    @Test
    void swingCallsSwingItemOnly() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);

        assertEquals(Boolean.TRUE, target.swing());
        verify(wearer).swingItem();
    }

    @Test
    void feedbackNotifiesClientForSwingUseAndModuleStartedStop() throws Exception {
        List<String> sent = new ArrayList<>();
        NeuralControlModuleTarget
            .setFeedbackSenderForTest((player, action, duration) -> sent.add(action + ":" + duration));
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        ItemStack held = heldStack();
        when(wearer.getHeldItem()).thenReturn(held);
        Config.neuralControlActionCooldownTicks = 0;
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);

        assertEquals(Boolean.TRUE, target.swing());
        assertEquals(Boolean.TRUE, target.use(40));
        when(wearer.isUsingItem()).thenReturn(true);
        when(wearer.getItemInUse()).thenReturn(held);
        target.onInvalidate(targetContext(target), NeuralModuleInvalidationReason.DISABLED);

        assertEquals(
            Arrays.asList(
                NeuralControlFeedbackMessage.ACTION_SWING + ":0",
                NeuralControlFeedbackMessage.ACTION_USE + ":40",
                NeuralControlFeedbackMessage.ACTION_STOP_USE + ":0"),
            sent);
        assertTrue(NeuralControlFeedbackMessage.ACTION_SWING == 0);
        assertTrue(NeuralControlFeedbackMessage.ACTION_USE == 1);
        assertTrue(NeuralControlFeedbackMessage.ACTION_STOP_USE == 2);
    }

    @Test
    void useValidatesDurationHeldItemAndTracksModuleStartedUse() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);

        assertFalse(target.use(10), "empty hand returns false");
        verify(wearer, never()).setItemInUse(any(ItemStack.class), anyInt());
        ItemStack held = heldStack();
        when(wearer.getHeldItem()).thenReturn(held);
        assertEquals(Boolean.TRUE, target.use(200));
        verify(wearer).setItemInUse(eq(held), eq(200));

        clock.set(2);
        when(wearer.isUsingItem()).thenReturn(true);
        when(wearer.getItemInUse()).thenReturn(held);
        target.onInvalidate(targetContext(target), NeuralModuleInvalidationReason.DISABLED);
        verify(wearer).clearItemInUse();

        NeuralControlModuleTarget nonInteger = targetWithWearer(world, wearer);
        assertThrows(LuaException.class, () -> nonInteger.use(0));
        assertThrows(LuaException.class, () -> nonInteger.use(-1));
        assertThrows(LuaException.class, () -> nonInteger.use(201));
        Config.neuralControlUseMaxDuration = 50;
        assertThrows(LuaException.class, () -> nonInteger.use(51));
        assertEquals(Boolean.TRUE, nonInteger.use(50));

        EntityPlayerMP inventoryWearer = playerMP(ALICE, world);
        when(inventoryWearer.getHeldItem()).thenReturn(null);
        when(inventoryWearer.inventory.getCurrentItem()).thenReturn(held);
        NeuralControlModuleTarget inventoryTarget = targetWithWearer(world, inventoryWearer);
        assertEquals(Boolean.TRUE, inventoryTarget.use(5));
        verify(inventoryWearer).setItemInUse(eq(held), eq(5));
    }

    @Test
    void invalidateStopsOnlyModuleStartedMatchingItemUse() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);
        TestContext context = targetContext(target);
        ItemStack held = heldStack();
        ItemStack other = heldStack();
        when(wearer.getHeldItem()).thenReturn(held);
        when(wearer.isUsingItem()).thenReturn(true);
        when(wearer.getItemInUse()).thenReturn(other);

        target.onInvalidate(context, NeuralModuleInvalidationReason.REMOVED);
        verify(wearer, never()).clearItemInUse();

        NeuralControlModuleTarget second = targetWithWearer(world, wearer);
        assertEquals(Boolean.TRUE, second.use(10));
        when(wearer.isUsingItem()).thenReturn(true);
        when(wearer.getItemInUse()).thenReturn(other);
        second.onInvalidate(targetContext(second), NeuralModuleInvalidationReason.DISABLED);
        verify(wearer, never()).clearItemInUse();

        NeuralControlModuleTarget third = targetWithWearer(world, wearer);
        assertEquals(Boolean.TRUE, third.use(10));
        when(wearer.isUsingItem()).thenReturn(true);
        when(wearer.getItemInUse()).thenReturn(held);
        third.onInvalidate(targetContext(third), NeuralModuleInvalidationReason.DISABLED);
        verify(wearer).clearItemInUse();
        assertThrows(LuaException.class, () -> third.look(0.0D, 0.0D));
    }

    @Test
    void walkValidatesHorizontalBoundsSpeedAndAppliesNormalizedNudge() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);
        Config.neuralControlActionCooldownTicks = 0;
        wearer.motionY = 0.25D;

        assertEquals(Boolean.TRUE, target.walk(3.0D, 0.0D, 4.0D, 0.5D));
        assertEquals(0.3D, wearer.motionX, 0.0001D);
        assertEquals(0.25D, wearer.motionY, 0.0D);
        assertEquals(0.4D, wearer.motionZ, 0.0001D);
        assertTrue(wearer.velocityChanged);

        double mx = wearer.motionX;
        double mz = wearer.motionZ;
        LuaException vertical = assertThrows(LuaException.class, () -> target.walk(0.0D, 0.1D, 1.0D, 0.5D));
        assertTrue(
            vertical.getMessage()
                .contains("launch"));
        assertThrows(LuaException.class, () -> target.walk(0.0D, 0.0D, 0.0D, 0.5D));
        assertThrows(LuaException.class, () -> target.walk(8.1D, 0.0D, 0.0D, 0.5D));
        assertThrows(LuaException.class, () -> target.walk(0.0D, 0.0D, -8.1D, 0.5D));
        assertThrows(LuaException.class, () -> target.walk(6.0D, 0.0D, 6.0D, 0.5D));
        assertThrows(LuaException.class, () -> target.walk(1.0D, 0.0D, 0.0D, 0.09D));
        assertThrows(LuaException.class, () -> target.walk(1.0D, 0.0D, 0.0D, 1.01D));
        assertThrows(LuaException.class, () -> target.walk(Double.NaN, 0.0D, 1.0D, 0.5D));
        assertThrows(LuaException.class, () -> target.walk(1.0D, 0.0D, Double.POSITIVE_INFINITY, 0.5D));
        assertThrows(LuaException.class, () -> target.walk(1.0D, 0.0D, 0.0D, Double.NEGATIVE_INFINITY));
        assertEquals(mx, wearer.motionX, 0.0D);
        assertEquals(mz, wearer.motionZ, 0.0D);

        Config.neuralControlWalkRange = 2.0F;
        Config.neuralControlWalkMaxSpeed = 2.0F;
        assertThrows(LuaException.class, () -> target.walk(0.0D, 0.0D, 2.1D, 0.5D));
        assertThrows(LuaException.class, () -> target.walk(1.0D, 0.0D, 0.0D, 2.1D));
        assertThrows(LuaException.class, () -> target.walk(2.0D, 0.0D, 2.0D, 0.5D));
        assertEquals(Boolean.TRUE, target.walk(2.0D, 0.0D, 0.0D, 2.0D));
    }

    @Test
    void actionBudgetAndCooldownAreDeterministicAndInvalidCallsDoNotConsume() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);
        Config.neuralControlMaxActionsPerSecond = 4;
        Config.neuralControlActionCooldownTicks = 0;

        clock.set(0);
        for (int i = 0; i < 4; i++) {
            assertEquals(Boolean.TRUE, target.swing());
        }
        assertThrows(LuaException.class, () -> target.swing());
        clock.set(19);
        assertThrows(LuaException.class, () -> target.swing());
        clock.set(20);
        for (int i = 0; i < 4; i++) {
            assertEquals(Boolean.TRUE, target.swing());
        }
        assertThrows(LuaException.class, () -> target.swing());

        NeuralControlModuleTarget cooldownTarget = targetWithWearer(world, wearer);
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 5;
        clock.set(100);
        assertEquals(Boolean.TRUE, cooldownTarget.swing());
        clock.set(104);
        assertThrows(LuaException.class, () -> cooldownTarget.swing());
        clock.set(105);
        assertEquals(Boolean.TRUE, cooldownTarget.swing());

        NeuralControlModuleTarget invalidTarget = targetWithWearer(world, wearer);
        Config.neuralControlMaxActionsPerSecond = 1;
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlLookMaxPitch = 10;
        clock.set(200);
        assertThrows(LuaException.class, () -> invalidTarget.look(0.0D, 11.0D));
        assertThrows(LuaException.class, () -> invalidTarget.walk(0.0D, 1.0D, 1.0D, 1.0D));
        assertFalse(invalidTarget.use(5));
        assertEquals(Boolean.TRUE, invalidTarget.look(0.0D, 10.0D));
        assertThrows(LuaException.class, () -> invalidTarget.look(0.0D, 0.0D));

        NeuralControlModuleTarget configTarget = targetWithWearer(world, wearer);
        Config.neuralControlLookMaxPitch = 90;
        Config.neuralControlMaxActionsPerSecond = 1;
        Config.neuralControlActionCooldownTicks = 10;
        clock.set(300);
        assertEquals(Boolean.TRUE, configTarget.look(0.0D, 0.0D));
        clock.set(301);
        assertThrows(LuaException.class, () -> configTarget.look(0.0D, 0.0D));
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlMaxActionsPerSecond = 2;
        assertEquals(Boolean.TRUE, configTarget.look(0.0D, 0.0D));
        assertThrows(LuaException.class, () -> configTarget.look(0.0D, 0.0D));
    }

    @Test
    void adapterExposesFixedK3MethodsWithDocsAndStrictArgumentCoercion() throws Exception {
        ComposedAdapter composed = MethodComposer.compose(new NeuralControlModuleAdapter());
        assertEquals(NeuralControlModuleAdapter.SOURCE_ID, composed.getSourceId());
        assertEquals("neural_control", composed.getType());
        List<String> allMethods = Arrays.asList(
            "attack",
            "damage",
            "dig",
            "disableAI",
            "dismount",
            "enableAI",
            "endLove",
            "explode",
            "extinguish",
            "follow",
            "getAttackTarget",
            "getEquipment",
            "getHealth",
            "getLook",
            "getPosition",
            "getVehicle",
            "getVelocity",
            "grow",
            "guard",
            "heal",
            "ignite",
            "isAIEnabled",
            "isAlive",
            "isBurning",
            "isInWater",
            "isOnGround",
            "isWalking",
            "jump",
            "launch",
            "look",
            "lookAt",
            "love",
            "mount",
            "propel",
            "setAngry",
            "setAttackTarget",
            "setBaby",
            "setMovementTarget",
            "setPersistent",
            "setPowered",
            "setTarget",
            "setTurnAngle",
            "shear",
            "shoot",
            "sit",
            "sneak",
            "sprint",
            "stop",
            "stopDigging",
            "swing",
            "teleport",
            "toggleJumping",
            "use",
            "walk");
        assertEquals(
            54,
            composed.getDocs()
                .size());
        assertEquals(
            54,
            composed.getMethods()
                .getNames().length);
        assertEquals(
            allMethods,
            Arrays.asList(
                composed.getMethods()
                    .getNames()));
        for (String name : allMethods) {
            assertTrue(
                composed.getDocs()
                    .stream()
                    .anyMatch(doc -> name.equals(doc.getName())),
                "missing kinetic method " + name);
        }
        assertTrue(
            composed.getDocs()
                .stream()
                .allMatch(
                    doc -> doc.getDescription() != null && !doc.getDescription()
                        .trim()
                        .isEmpty()));
        assertTrue(
            composed.getDocs()
                .stream()
                .allMatch(
                    doc -> doc.getArgs()
                        .stream()
                        .allMatch(
                            arg -> arg.getName() != null && !arg.getName()
                                .trim()
                                .isEmpty()
                                && arg.getDescription() != null
                                && !arg.getDescription()
                                    .trim()
                                    .isEmpty())));
        assertEquals(2, docArgs(composed, "look"));
        assertEquals(3, docArgs(composed, "launch"));
        assertEquals(0, docArgs(composed, "swing"));
        assertEquals(1, docArgs(composed, "use"));
        assertEquals(4, docArgs(composed, "walk"));
        assertEquals(0, docArgs(composed, "disableAI"));
        assertEquals(0, docArgs(composed, "enableAI"));
        assertEquals(0, docArgs(composed, "isWalking"));
        assertEquals(3, docArgs(composed, "teleport"));
        assertEquals(0, docArgs(composed, "explode"));
        assertEquals(2, docArgs(composed, "shoot"));
        assertEquals(1, docArgs(composed, "propel"));
        assertEquals(3, docArgs(composed, "setTarget"));
        assertEquals(3, docArgs(composed, "setAttackTarget"));
        assertEquals(3, docArgs(composed, "setMovementTarget"));
        assertEquals(1, docArgs(composed, "setTurnAngle"));
        assertEquals(0, docArgs(composed, "toggleJumping"));
        assertEquals(1, docArgs(composed, "dig"));
        assertEquals(0, docArgs(composed, "stopDigging"));
        assertEquals(0, docArgs(composed, "getHealth"));
        assertEquals(0, docArgs(composed, "getPosition"));
        assertEquals(0, docArgs(composed, "getLook"));
        assertEquals(0, docArgs(composed, "getVelocity"));
        assertEquals(0, docArgs(composed, "getAttackTarget"));
        assertEquals(1, docArgs(composed, "getEquipment"));
        assertEquals(0, docArgs(composed, "getVehicle"));
        assertEquals(0, docArgs(composed, "isOnGround"));
        assertEquals(0, docArgs(composed, "isInWater"));
        assertEquals(0, docArgs(composed, "isBurning"));
        assertEquals(0, docArgs(composed, "isAlive"));
        assertEquals(0, docArgs(composed, "isAIEnabled"));
        assertEquals(0, docArgs(composed, "stop"));
        assertEquals(0, docArgs(composed, "jump"));
        assertEquals(3, docArgs(composed, "lookAt"));
        assertEquals(2, docArgs(composed, "follow"));
        assertEquals(4, docArgs(composed, "guard"));
        assertEquals(1, docArgs(composed, "sneak"));
        assertEquals(1, docArgs(composed, "sprint"));
        assertEquals(1, docArgs(composed, "mount"));
        assertEquals(0, docArgs(composed, "dismount"));
        assertEquals(1, docArgs(composed, "attack"));
        assertEquals(1, docArgs(composed, "ignite"));
        assertEquals(0, docArgs(composed, "extinguish"));
        assertEquals(1, docArgs(composed, "damage"));
        assertEquals(1, docArgs(composed, "heal"));
        assertEquals(1, docArgs(composed, "sit"));
        assertEquals(0, docArgs(composed, "love"));
        assertEquals(0, docArgs(composed, "endLove"));
        assertEquals(1, docArgs(composed, "setBaby"));
        assertEquals(0, docArgs(composed, "grow"));
        assertEquals(0, docArgs(composed, "shear"));
        assertEquals(1, docArgs(composed, "setAngry"));
        assertEquals(1, docArgs(composed, "setPowered"));
        assertEquals(1, docArgs(composed, "setPersistent"));
        for (String name : allMethods) {
            List<String> expected = Collections.singletonList(ReturnType.BOOLEAN.getName());
            if (name.equals("getEquipment")) {
                expected = Collections.singletonList(ReturnType.TABLE.getName());
            } else if (name.equals("getAttackTarget") || name.equals("getVehicle")) {
                expected = Collections.singletonList(ReturnType.NUMBER.getName());
            } else if (name.equals("getHealth") || name.equals("getLook")) {
                expected = Arrays.asList(ReturnType.NUMBER.getName(), ReturnType.NUMBER.getName());
            } else if (name.equals("getPosition") || name.equals("getVelocity")) {
                expected = Arrays
                    .asList(ReturnType.NUMBER.getName(), ReturnType.NUMBER.getName(), ReturnType.NUMBER.getName());
            }
            assertEquals(
                expected,
                composed.getDocs()
                    .stream()
                    .filter(doc -> name.equals(doc.getName()))
                    .findFirst()
                    .get()
                    .getReturnTypes(),
                "return types for " + name);
        }
        assertEquals(
            13,
            MethodComposer.compose(new NeuralHostAdapter())
                .getDocs()
                .size());

        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);
        IPeripheral peripheral = AdapterRegistry.peripheralFor(target, 2);
        assertNotNull(peripheral);
        assertEquals(54, peripheral.getMethodNames().length);

        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "look", "bad", 0.0D));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "look", true, 0.0D));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "look", 0.0D));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "look", 0.0D, 0.0D, 1.0D));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "use", 1.5D));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "use", "5"));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "use", 5.0D, 6.0D));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "walk", 1.0D, 0.0D, 0.0D, "fast"));
        assertThrows(LuaException.class, () -> callPeripheral(peripheral, "swing", 1.0D));
        assertEquals(0.0F, wearer.rotationYaw, 0.001F);
        verify(wearer, never()).swingItem();
    }

    @Test
    void adapterLaunchAndWalkDelegateThroughFixedSurface() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);
        Config.neuralControlActionCooldownTicks = 0;
        IPeripheral peripheral = AdapterRegistry.peripheralFor(target, 2);
        assertNotNull(peripheral);

        assertEquals(Boolean.TRUE, callPeripheral(peripheral, "launch", 0.0D, -20.0D, 0.5D));
        assertTrue(wearer.velocityChanged);
        assertTrue(wearer.motionY > 0.0D);
        assertEquals(Boolean.TRUE, callPeripheral(peripheral, "walk", 1.0D, 0.0D, 0.0D, 0.5D));
        assertTrue(wearer.motionX > 0.0D);
        assertEquals(
            Arrays.asList(
                "attack",
                "damage",
                "dig",
                "disableAI",
                "dismount",
                "enableAI",
                "endLove",
                "explode",
                "extinguish",
                "follow",
                "getAttackTarget",
                "getEquipment",
                "getHealth",
                "getLook",
                "getPosition",
                "getVehicle",
                "getVelocity",
                "grow",
                "guard",
                "heal",
                "ignite",
                "isAIEnabled",
                "isAlive",
                "isBurning",
                "isInWater",
                "isOnGround",
                "isWalking",
                "jump",
                "launch",
                "look",
                "lookAt",
                "love",
                "mount",
                "propel",
                "setAngry",
                "setAttackTarget",
                "setBaby",
                "setMovementTarget",
                "setPersistent",
                "setPowered",
                "setTarget",
                "setTurnAngle",
                "shear",
                "shoot",
                "sit",
                "sneak",
                "sprint",
                "stop",
                "stopDigging",
                "swing",
                "teleport",
                "toggleJumping",
                "use",
                "walk"),
            Arrays.asList(peripheral.getMethodNames()));
    }

    @Test
    void clientSyncAndFeedbackFailuresDoNotBreakActions() throws Exception {
        World world = world(0);
        EntityPlayerMP wearer = playerMP(ALICE, world);
        NetHandlerPlayServer handler = mock(NetHandlerPlayServer.class);
        doThrow(new IllegalStateException("network down")).when(handler)
            .setPlayerLocation(
                any(Double.class),
                any(Double.class),
                any(Double.class),
                any(Float.class),
                any(Float.class));
        wearer.playerNetServerHandler = handler;
        Config.neuralControlActionCooldownTicks = 0;
        NeuralControlModuleTarget target = targetWithWearer(world, wearer);

        assertEquals(Boolean.TRUE, target.look(45.0D, 10.0D));
        assertEquals(45.0F, wearer.rotationYaw, 0.001F);

        NeuralControlModuleTarget.setFeedbackSenderForTest(
            (player, action, duration) -> { throw new IllegalStateException("feedback channel down"); });
        assertEquals(Boolean.TRUE, target.swing());
        verify(wearer).swingItem();
    }

    @Test
    void lifecyclePathsThroughManagerInvalidateAndClearState() throws Exception {
        World world0 = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world0);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlMaxActionsPerSecond = 2;

        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject handle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(handle);
        assertEquals(Boolean.TRUE, call(handle, "look", 0.0D, 0.0D));
        clock.set(1);
        assertEquals(Boolean.TRUE, call(handle, "look", 0.0D, 0.0D));
        clock.set(2);
        assertThrows(LuaException.class, () -> call(handle, "look", 0.0D, 0.0D));

        // Unwear.
        slot.setStack(null);
        alice.inventory.mainInventory[0] = stack;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertThrows(LuaException.class, () -> call(handle, "look", 0.0D, 0.0D));
        alice.inventory.mainInventory[0] = null;
        slot.setStack(stack);
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject second = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(second);
        assertNotEquals(handle, second);
        assertEquals(Boolean.TRUE, call(second, "look", 0.0D, 0.0D));
        clock.set(3);
        assertEquals(Boolean.TRUE, call(second, "look", 0.0D, 0.0D));

        // Death.
        alice.isDead = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(second, "look", 0.0D, 0.0D));
        alice.isDead = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject third = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(third);

        // Dimension change.
        World world1 = world(1);
        alice.worldObj = world1;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(third, "look", 0.0D, 0.0D));
        ILuaObject fourth = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(fourth);
        assertNotEquals(third, fourth);

        // Duplicate identity.
        alice.inventory.mainInventory[0] = stack.copy();
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(fourth, "look", 0.0D, 0.0D));
        alice.inventory.mainInventory[0] = null;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject fifth = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(fifth);

        // Owner mismatch.
        NeuralNbt.setOwner(stack, BOB);
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        assertThrows(LuaException.class, () -> call(fifth, "look", 0.0D, 0.0D));
        NeuralNbt.setOwner(stack, ALICE);
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject sixth = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(sixth);

        // Config disable.
        Config.neuralControlEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(sixth, "look", 0.0D, 0.0D));
        assertNull(
            NeuralHostManager.getActiveHost(ALICE)
                .getModule(NeuralControlModuleDefinition.ID, computer(1000)));
        Config.neuralControlEnabled = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject seventh = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(seventh);

        // Logout.
        NeuralHostManager.setPlayerSourceForTest(Collections::emptyList);
        NeuralHostManager.scan(Collections.emptyList());
        assertThrows(LuaException.class, () -> call(seventh, "look", 0.0D, 0.0D));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject eighth = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(eighth);

        // Server stop.
        NeuralHostManager.resetForTest();
        assertThrows(LuaException.class, () -> call(eighth, "look", 0.0D, 0.0D));
    }

    @Test
    void managerLifecycleStopsUseStartedByKineticOnConfigDisable() throws Exception {
        World world = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world);
        ItemStack held = heldStack();
        when(alice.getHeldItem()).thenReturn(held);
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject handle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(NeuralControlModuleDefinition.ID, computer(1000));
        assertNotNull(handle);
        assertEquals(Boolean.TRUE, call(handle, "use", 40.0D));
        when(alice.isUsingItem()).thenReturn(true);
        when(alice.getItemInUse()).thenReturn(held);

        Config.neuralControlEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        verify(alice).clearItemInUse();
        assertThrows(LuaException.class, () -> call(handle, "use", 40.0D));
    }

    @Test
    void managerDoesNotStopExternalItemUseOnInvalidation() throws Exception {
        World world = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world);
        when(alice.isUsingItem()).thenReturn(true);
        when(alice.getItemInUse()).thenReturn(heldStack());
        ItemStack stack = neuralStack();
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));

        Config.neuralControlEnabled = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        verify(alice, never()).clearItemInUse();
    }

    private void installStoredTestModule() {
        NeuralModuleRegistry.register(new NeuralModuleDefinition() {

            @Override
            public String getId() {
                return TEST_MODULE_ID;
            }

            @Override
            public Object createTarget(NeuralModuleContext context) {
                return new TestStoredTarget();
            }
        });
        AdapterRegistry.register(new IPeripheralAdapter() {

            @Override
            public String getSourceId() {
                return "fuzziperipherals_test_stored_kinetic";
            }

            @Override
            public Class<?> getTargetClass() {
                return TestStoredTarget.class;
            }

            @ScriptCallable(
                name = "ping",
                description = "Ping the stored test module.",
                returnTypes = { ReturnType.STRING })
            public String ping(TestStoredTarget target) {
                return "pong";
            }
        });
    }

    private static final class TestStoredTarget {
    }

    private TestContext newContext(World world, UUID owner) {
        UUID hostId = UUID.randomUUID();
        NeuralComputer computer = new NeuralComputer(world, 1000, "neural_control", 1, hostId, owner);
        PlayerNeuralHost host = new PlayerNeuralHost(owner, hostId, 1000, "Alice");
        host.attachComputer(computer);
        return new TestContext(host, computer, world, owner.toString());
    }

    private NeuralControlModuleTarget newTarget(TestContext context) {
        NeuralControlModuleTarget target = (NeuralControlModuleTarget) new NeuralControlModuleDefinition()
            .createTarget(context);
        target.onActivate(context);
        return target;
    }

    private NeuralControlModuleTarget targetWithWearer(World world, EntityPlayer wearer) {
        TestContext context = newContext(world, ALICE);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> wearer);
        NeuralControlModuleTarget target = newTarget(context);
        return target;
    }

    private TestContext targetContext(NeuralControlModuleTarget target) {
        // The direct-action helper contexts stay reachable through the same test fixture.
        try {
            Field field = NeuralControlModuleTarget.class.getDeclaredField("context");
            field.setAccessible(true);
            return (TestContext) field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static int docArgs(ComposedAdapter composed, String name) {
        return composed.getDocs()
            .stream()
            .filter(doc -> name.equals(doc.getName()))
            .findFirst()
            .get()
            .getArgs()
            .size();
    }

    private static Object call(ILuaObject object, String method, Object... args) throws Exception {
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

    private static Object callPeripheral(IPeripheral peripheral, String method, Object... args) throws Exception {
        List<String> names = Arrays.asList(peripheral.getMethodNames());
        int index = names.indexOf(method);
        assertTrue(index >= 0, "missing method " + method);
        Object result = peripheral.callMethodResult(mock(IComputerAccess.class), null, index, args);
        if (result instanceof Object[]) {
            Object[] values = (Object[]) result;
            return values.length == 0 ? null : values[0];
        }
        return result;
    }

    private static IComputerAccess computer(int id) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(id);
        return computer;
    }

    private static ItemStack bareNeuralStack() {
        return new ItemStack(new ItemNeuralInterface());
    }

    private static ItemStack physicalKineticStack() {
        return TestNeuralModuleItems.neuralControlStack();
    }

    private static ItemStack neuralStack() {
        ItemStack stack = bareNeuralStack();
        assertTrue(NeuralModuleStorage.install(stack, NeuralControlModuleDefinition.ID, physicalKineticStack(), null));
        return stack;
    }

    private static ItemStack heldStack() {
        return new ItemStack(new ItemNeuralInterface());
    }

    private static EntityPlayerMP playerMP(UUID uuid, World world) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getHeldItem()).thenReturn(null);
        player.worldObj = world;
        player.inventory = mock(InventoryPlayer.class);
        player.inventory.mainInventory = new ItemStack[36];
        player.inventory.armorInventory = new ItemStack[4];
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
        when(world.getTotalWorldTime()).thenReturn(0L);
        return world;
    }

    private static final class TestContext implements NeuralModuleContext {

        private final PlayerNeuralHost host;
        private final NeuralComputer computer;
        private final World world;
        private final ItemStack moduleStack = physicalKineticStack();
        private String ownerId;
        private boolean active = true;
        private NeuralHost hostOverride;

        private TestContext(PlayerNeuralHost host, NeuralComputer computer, World world, String ownerId) {
            this.host = host;
            this.computer = computer;
            this.world = world;
            this.ownerId = ownerId;
        }

        @Override
        public ItemStack getModuleStack() {
            return active ? moduleStack.copy() : null;
        }

        @Override
        public boolean updateModuleStack(ItemStack stack) {
            return false;
        }

        @Override
        public NeuralHost getHost() {
            return hostOverride != null ? hostOverride : host;
        }

        @Override
        public String getModuleId() {
            return NeuralControlModuleDefinition.ID;
        }

        @Override
        public String getOwnerId() {
            return active ? ownerId : null;
        }

        @Override
        public String getOwner() {
            return active ? "Alice" : null;
        }

        @Override
        public World getWorld() {
            return active ? world : null;
        }

        @Override
        public NeuralComputer getComputer() {
            return active ? computer : null;
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public int getMaxDataBytes() {
            return Config.neuralMaxModuleDataBytes;
        }

        @Override
        public NBTTagCompound getData() {
            return null;
        }

        @Override
        public boolean setData(NBTTagCompound data) {
            return false;
        }
    }

    private static final class TestSlot implements NeuralSlot {

        private ItemStack stack;

        void setStack(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public ItemStack get(EntityPlayer player) {
            return stack;
        }

        @Override
        public void set(EntityPlayer player, ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public String getName() {
            return "brain";
        }

        @Override
        public boolean isAvailable() {
            return true;
        }
    }
}
