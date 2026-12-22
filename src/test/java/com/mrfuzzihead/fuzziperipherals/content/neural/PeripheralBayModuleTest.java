package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.rack.RackModules;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.MethodComposer;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class PeripheralBayModuleTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldDocs;
    private int oldRackSlots;
    private String[] oldAllowlist;
    private String[] oldDenylist;
    private ServerComputerRegistry previousRegistry;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldDocs = Config.docsEnabled;
        oldRackSlots = Config.neuralRackSlots;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.docsEnabled = false;
        Config.neuralRackSlots = 3;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];
        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        RackModules.clear();
        TestPeripheralBayHardware.registerProviders();
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
        PeripheralBayModuleDefinition.register();
        NeuralHostManager.resetForTest();
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
        NeuralModuleRegistry.reset();
        AdapterRegistry.clear();
        RackModules.clear();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.docsEnabled = oldDocs;
        Config.neuralRackSlots = oldRackSlots;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
    }

    @Test
    void definitionAndAdapterExposeOnlyListAndWrapPlusDocsHelper() throws Exception {
        PeripheralBayModuleDefinition.register();
        assertEquals(1, NeuralModuleRegistry.size());
        assertTrue(AdapterRegistry.isRegistered(PeripheralBayAdapter.SOURCE_ID));
        assertFalse(new PeripheralBayModuleDefinition().isBuiltIn());

        ItemStack bayStack = TestNeuralModuleItems.peripheralBayStack();
        TestContext context = context(bayStack, ALICE);
        assertTrue(new PeripheralBayModuleDefinition().isSupported(context));
        TestContext wrongItem = context(TestNeuralModuleItems.neuralControlStack(), ALICE);
        assertFalse(new PeripheralBayModuleDefinition().isSupported(wrongItem));
        TestContext noItem = context(null, ALICE);
        assertFalse(new PeripheralBayModuleDefinition().isSupported(noItem));
        Config.neuralEnabled = false;
        assertFalse(new PeripheralBayModuleDefinition().isSupported(context));
        Config.neuralEnabled = true;

        ItemStack malformed = TestNeuralModuleItems.peripheralBayStack();
        NBTTagCompound bad = new NBTTagCompound();
        bad.setString(PeripheralBayStorage.BAY_TAG, "bad");
        malformed.setTagCompound(bad);
        assertFalse(new PeripheralBayModuleDefinition().isSupported(context(malformed, ALICE)));

        ComposedAdapter composed = MethodComposer.compose(new PeripheralBayAdapter());
        assertEquals(PeripheralBayAdapter.SOURCE_ID, composed.getSourceId());
        assertEquals("neural_peripheral_bay", composed.getType());
        assertEquals(
            Arrays.asList("list", "wrap"),
            Arrays.asList(
                composed.getMethods()
                    .getNames()));
        assertEquals(
            2,
            composed.getDocs()
                .size());
        assertEquals(
            Collections.singletonList(ReturnType.TABLE.getName()),
            composed.getDocs()
                .stream()
                .filter(doc -> "list".equals(doc.getName()))
                .findFirst()
                .get()
                .getReturnTypes());
        assertEquals(
            Collections.singletonList(ReturnType.OBJECT.getName()),
            composed.getDocs()
                .stream()
                .filter(doc -> "wrap".equals(doc.getName()))
                .findFirst()
                .get()
                .getReturnTypes());
        assertEquals(
            1,
            composed.getDocs()
                .stream()
                .filter(doc -> "wrap".equals(doc.getName()))
                .findFirst()
                .get()
                .getArgs()
                .size());

        PeripheralBayTarget target = activate(bayStack);
        IPeripheral peripheral = AdapterRegistry.peripheralFor(target, 2);
        assertNotNull(peripheral);
        assertEquals(Arrays.asList("list", "wrap"), Arrays.asList(peripheral.getMethodNames()));
        Config.docsEnabled = true;
        IPeripheral withDocs = AdapterRegistry.peripheralFor(target, 2);
        List<String> withDocsMethods = Arrays.asList(withDocs.getMethodNames());
        assertTrue(withDocsMethods.contains("getAdvancedMethodsData"));
        assertTrue(withDocsMethods.contains("list"));
        assertTrue(withDocsMethods.contains("wrap"));
    }

    @Test
    void listWrapSelectionForwardingAndPerComputerAttachDeduplication() throws Exception {
        World world = world(0);
        ItemStack bayStack = TestNeuralModuleItems.peripheralBayStack();
        assertTrue(PeripheralBayStorage.addHardware(bayStack, TestPeripheralBayHardware.acceptedStack(), world));
        assertTrue(PeripheralBayStorage.addHardware(bayStack, TestPeripheralBayHardware.acceptedStack(), world));
        TestPeripheralBayHardware.resetCreated();
        TestContext context = context(bayStack, ALICE);
        PeripheralBayTarget target = activate(context);
        assertEquals(2, target.getHardwareCount());
        assertEquals(2, TestPeripheralBayHardware.CREATED_PERIPHERALS.size());
        TestPeripheralBayHardware.TestPeripheral first = TestPeripheralBayHardware.CREATED_PERIPHERALS.get(0);
        TestPeripheralBayHardware.TestPeripheral second = TestPeripheralBayHardware.CREATED_PERIPHERALS.get(1);

        List<Map<Object, Object>> listed = target.list();
        assertEquals(2, listed.size());
        assertEquals(
            1,
            listed.get(0)
                .get("index"));
        assertEquals(
            "test_sensor",
            listed.get(0)
                .get("type"));
        assertEquals(
            "Test Sensor",
            listed.get(0)
                .get("name"));
        assertEquals(
            2,
            listed.get(1)
                .get("index"));

        IComputerAccess computerA = computer(1);
        IComputerAccess computerB = computer(2);
        ILuaObject firstWrapper = (ILuaObject) target.wrap(1.0D, computerA);
        assertEquals(Arrays.asList("ping"), Arrays.asList(firstWrapper.getMethodNames()));
        assertEquals("pong:1", call(firstWrapper, "ping"));
        assertEquals(1, first.callCount);
        ILuaObject sameAgain = (ILuaObject) target.wrap(1.0D, computerA);
        assertNotNull(sameAgain);
        assertEquals(1, first.attachedSet.size(), "same computer attaches only once");
        assertEquals(1, first.attached.size());
        ILuaObject onB = (ILuaObject) target.wrap(1.0D, computerB);
        assertNotNull(onB);
        assertEquals(2, first.attachedSet.size());
        assertEquals(2, first.attached.size());

        ILuaObject byType = (ILuaObject) target.wrap("test_sensor", computerA);
        assertEquals("pong:2", call(byType, "ping"));
        assertEquals(2, first.callCount);
        ILuaObject secondWrapper = (ILuaObject) target.wrap(2.0D, computerA);
        assertNotNull(secondWrapper);
        assertEquals("pong:1", call(secondWrapper, "ping"));
        assertEquals(1, second.callCount);

        assertThrows(LuaException.class, () -> target.wrap(0.0D, computerA));
        assertThrows(LuaException.class, () -> target.wrap(3.0D, computerA));
        assertThrows(LuaException.class, () -> target.wrap(1.5D, computerA));
        assertThrows(LuaException.class, () -> target.wrap("missing", computerA));
        assertThrows(LuaException.class, () -> target.wrap(new Object(), computerA));

        // Live hardware removal invalidates old wrappers and detaches per-computer attachments; reinsertion is fresh.
        ItemStack updated = context.getModuleStack();
        assertTrue(PeripheralBayStorage.removeHardware(updated, 0, world));
        context.setModuleStackForTest(updated);
        // A wrapper call also revalidates the live bay payload immediately, even before the next server tick.
        assertThrows(LuaException.class, () -> call(firstWrapper, "ping"));
        target.onServerTick(context);
        assertNotNull(first.detached);
        assertTrue(first.detached.contains(computerA));
        assertTrue(first.detached.contains(computerB));
        assertTrue(second.detached.contains(computerA));
        assertThrows(LuaException.class, () -> call(firstWrapper, "ping"));
        assertThrows(LuaException.class, () -> call(secondWrapper, "ping"));
        assertThrows(LuaException.class, () -> firstWrapper.callMethod(null, 0, new Object[0]));
        assertEquals(
            1,
            target.list()
                .size());
        assertEquals(1, target.getHardwareCount());
        TestPeripheralBayHardware.resetCreated();
        // Give the reload fresh handles and ensure a fresh wrapper operates again.
        ItemStack updatedAgain = context.getModuleStack();
        assertTrue(PeripheralBayStorage.addHardware(updatedAgain, TestPeripheralBayHardware.acceptedStack(), world));
        context.setModuleStackForTest(updatedAgain);
        target.onServerTick(context);
        TestPeripheralBayHardware.resetCreated();
        assertNotNull(target.wrap(1.0D, computerA));
    }

    @Test
    void hardwareStorageRejectsInvalidItemsAndPreservesExactPayloadAndTileNbt() {
        World world = world(0);
        ItemStack bayStack = TestNeuralModuleItems.peripheralBayStack();
        assertTrue(PeripheralBayStorage.isStructurallyValid(bayStack));
        assertTrue(PeripheralBayStorage.isAcceptedHardware(TestPeripheralBayHardware.acceptedStack(), world));
        assertFalse(PeripheralBayStorage.isAcceptedHardware(TestPeripheralBayHardware.excludedStack(), world));
        assertFalse(PeripheralBayStorage.isAcceptedHardware(TestPeripheralBayHardware.filteredStack(), world));
        assertFalse(PeripheralBayStorage.isAcceptedHardware(new ItemStack(net.minecraft.init.Items.stick), world));

        ItemStack sensor = TestPeripheralBayHardware.acceptedStack();
        NBTTagCompound marker = new NBTTagCompound();
        marker.setString("sensorNbt", "keep");
        sensor.setTagCompound(marker);
        assertTrue(PeripheralBayStorage.addHardware(bayStack, sensor, world));
        ItemStack stored = PeripheralBayStorage.getHardware(bayStack, 0);
        assertEquals(
            "keep",
            stored.getTagCompound()
                .getString("sensorNbt"));

        String before = bayStack.getTagCompound()
            .toString();
        assertFalse(PeripheralBayStorage.setHardware(bayStack, 0, TestPeripheralBayHardware.excludedStack(), world));
        assertFalse(PeripheralBayStorage.setHardware(bayStack, 0, TestPeripheralBayHardware.filteredStack(), world));
        assertFalse(
            PeripheralBayStorage.setHardware(bayStack, 0, new ItemStack(net.minecraft.init.Items.stick), world));
        ItemStack oversized = TestPeripheralBayHardware.acceptedStack();
        oversized.stackSize = 2;
        assertFalse(PeripheralBayStorage.setHardware(bayStack, 0, oversized, world));
        assertFalse(PeripheralBayStorage.setHardware(bayStack, -1, TestPeripheralBayHardware.acceptedStack(), world));
        assertEquals(
            before,
            bayStack.getTagCompound()
                .toString());

        NBTTagCompound tile = new NBTTagCompound();
        tile.setInteger("testValue", 11);
        assertTrue(PeripheralBayStorage.updateTileNbt(bayStack, 0, tile));
        assertEquals(
            11,
            PeripheralBayStorage.getTileNbt(bayStack, 0)
                .getInteger("testValue"));

        Config.neuralRackSlots = 1;
        assertFalse(PeripheralBayStorage.addHardware(bayStack, TestPeripheralBayHardware.acceptedStack(), world));
        assertFalse(PeripheralBayStorage.setHardware(bayStack, 1, TestPeripheralBayHardware.acceptedStack(), world));
        Config.neuralRackSlots = 3;

        assertTrue(PeripheralBayStorage.removeHardware(bayStack, 0, world));
        assertTrue(
            PeripheralBayStorage.readEntries(bayStack)
                .isEmpty());
        assertNull(bayStack.getTagCompound());

        // Malformed and unsupported structures are rejected without overwriting NBT.
        ItemStack malformed = TestNeuralModuleItems.peripheralBayStack();
        NBTTagCompound badRoot = new NBTTagCompound();
        badRoot.setString(PeripheralBayStorage.BAY_TAG, "bad");
        malformed.setTagCompound(badRoot);
        String badBefore = malformed.getTagCompound()
            .toString();
        assertFalse(PeripheralBayStorage.isStructurallyValid(malformed));
        assertFalse(PeripheralBayStorage.setHardware(malformed, 0, TestPeripheralBayHardware.acceptedStack(), world));
        assertEquals(
            badBefore,
            malformed.getTagCompound()
                .toString());

        ItemStack unsupported = TestNeuralModuleItems.peripheralBayStack();
        NBTTagCompound future = new NBTTagCompound();
        future.setInteger(PeripheralBayStorage.SCHEMA_TAG, 99);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag(PeripheralBayStorage.BAY_TAG, future);
        unsupported.setTagCompound(root);
        String unsupportedBefore = unsupported.getTagCompound()
            .toString();
        assertFalse(PeripheralBayStorage.isStructurallyValid(unsupported));
        assertFalse(PeripheralBayStorage.clear(unsupported));
        assertEquals(
            unsupportedBefore,
            unsupported.getTagCompound()
                .toString());
    }

    @Test
    void tileNbtSavesLoadsAndTickingHonorsActiveLoadedState() throws Exception {
        World world = world(0);
        ItemStack bayStack = TestNeuralModuleItems.peripheralBayStack();
        assertTrue(PeripheralBayStorage.addHardware(bayStack, TestPeripheralBayHardware.acceptedStack(), world));
        NBTTagCompound tile = new NBTTagCompound();
        tile.setInteger("testValue", 7);
        assertTrue(PeripheralBayStorage.updateTileNbt(bayStack, 0, tile));

        TestPeripheralBayHardware.resetCreated();
        TestContext context = context(bayStack, ALICE);
        PeripheralBayTarget target = activate(context);
        TestPeripheralBayHardware.TestTileEntity loadedTile = TestPeripheralBayHardware.lastTile();
        assertNotNull(loadedTile);
        assertEquals(7, loadedTile.value);

        target.onServerTick(context);
        assertEquals(8, loadedTile.value);
        assertTrue(context.updateCount > 0);
        ItemStack savedStack = context.getModuleStack();
        assertEquals(
            8,
            PeripheralBayStorage.getTileNbt(savedStack, 0)
                .getInteger("testValue"));

        // New activation restores the saved tile NBT from the bay item payload.
        TestPeripheralBayHardware.resetCreated();
        TestContext reloadedContext = context(savedStack, ALICE);
        PeripheralBayTarget reloaded = activate(reloadedContext);
        TestPeripheralBayHardware.TestTileEntity restoredTile = TestPeripheralBayHardware.lastTile();
        assertEquals(8, restoredTile.value);
        assertNotNull(reloaded.list());

        // Inactive/unloaded contexts never tick the contained hardware.
        reloadedContext.active = false;
        reloaded.onServerTick(reloadedContext);
        assertEquals(8, restoredTile.value);

        // Remote/client worlds are not ticked by server hardware logic.
        TestContext clientContext = context(savedStack, ALICE);
        clientContext.world = world(true);
        TestPeripheralBayHardware.resetCreated();
        PeripheralBayTarget remoteTarget = activate(clientContext);
        TestPeripheralBayHardware.TestTileEntity remoteTile = TestPeripheralBayHardware.lastTile();
        assertEquals(8, remoteTile.value);
        remoteTarget.onServerTick(clientContext);
        assertEquals(8, remoteTile.value, "remote client worlds must not tick bay hardware");
    }

    @Test
    void invalidationReasonsDetachWrappersAndRejectEveryStaleCall() throws Exception {
        for (NeuralModuleInvalidationReason reason : NeuralModuleInvalidationReason.values()) {
            World world = world(0);
            ItemStack bayStack = TestNeuralModuleItems.peripheralBayStack();
            assertTrue(PeripheralBayStorage.addHardware(bayStack, TestPeripheralBayHardware.acceptedStack(), world));
            TestPeripheralBayHardware.resetCreated();
            TestContext context = context(bayStack, ALICE);
            PeripheralBayTarget target = activate(context);
            TestPeripheralBayHardware.TestPeripheral peripheral = TestPeripheralBayHardware.lastPeripheral();
            IComputerAccess computer = computer(10);
            ILuaObject wrapper = (ILuaObject) target.wrap(1.0D, computer);
            assertTrue(peripheral.attachedSet.contains(computer));

            target.onInvalidate(context, reason);
            assertEquals(0, target.getHardwareCount());
            assertTrue(peripheral.detached.contains(computer));
            assertThrows(LuaException.class, () -> call(wrapper, "ping"));
            assertThrows(LuaException.class, () -> target.list());
            assertThrows(LuaException.class, () -> target.wrap(1.0D, computer));
        }
    }

    @Test
    void moduleRemovalReinsertionAndManagerLifecyclesInvalidateWrappers() throws Exception {
        World world0 = world(0);
        EntityPlayerMP alice = playerMP(ALICE, world0);
        TestSlot slot = new TestSlot();
        NeuralSlots.setActive(slot);
        AtomicInteger ids = new AtomicInteger(1000);
        NeuralHostManager.setComputerIdAllocatorForTest(w -> ids.getAndIncrement());
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));

        ItemStack bayStack = TestNeuralModuleItems.peripheralBayStack();
        assertTrue(PeripheralBayStorage.addHardware(bayStack, TestPeripheralBayHardware.acceptedStack(), world0));
        TestPeripheralBayHardware.resetCreated();
        ItemStack neural = new ItemStack(new ItemNeuralInterface());
        assertTrue(NeuralModuleStorage.install(neural, PeripheralBayModuleDefinition.ID, bayStack, null));
        slot.stack = neural;
        NeuralHostManager.scan(Collections.singletonList(alice));

        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);
        assertNotNull(host);
        assertEquals(Collections.singletonList(PeripheralBayModuleDefinition.ID), host.listModules());
        IComputerAccess computer = computer(1000);
        ILuaObject bayHandle = host.getModule(PeripheralBayModuleDefinition.ID, computer);
        assertNotNull(bayHandle);
        assertEquals(Arrays.asList("list", "wrap"), Arrays.asList(bayHandle.getMethodNames()));
        ILuaObject wrapper = (ILuaObject) call(bayHandle, "wrap", 1.0D);
        assertNotNull(wrapper);
        TestPeripheralBayHardware.TestPeripheral firstPeripheral = TestPeripheralBayHardware.CREATED_PERIPHERALS
            .get(TestPeripheralBayHardware.CREATED_PERIPHERALS.size() - 1);
        assertEquals("pong:1", call(wrapper, "ping"));
        assertTrue(firstPeripheral.attachedSet.contains(computer));

        // Module removal from item storage invalidates the module handle and detached hardware wrappers.
        assertTrue(NeuralModuleStorage.remove(neural, PeripheralBayModuleDefinition.ID));
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(wrapper, "ping"));
        assertThrows(LuaException.class, () -> call(bayHandle, "list"));
        assertFalse(host.hasModule(PeripheralBayModuleDefinition.ID));
        assertTrue(firstPeripheral.detached.contains(computer));

        // Reinserting the exact bay item stack restores hardware and yields fresh handles/wrappers.
        assertTrue(NeuralModuleStorage.install(neural, PeripheralBayModuleDefinition.ID, bayStack, null));
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject freshHandle = host.getModule(PeripheralBayModuleDefinition.ID, computer);
        assertNotNull(freshHandle);
        assertNotEquals(bayHandle, freshHandle);
        ILuaObject freshWrapper = (ILuaObject) call(freshHandle, "wrap", 1.0D);
        assertNotNull(freshWrapper);
        assertEquals("pong:1", call(freshWrapper, "ping"));

        // Unwear.
        slot.stack = null;
        alice.inventory.mainInventory[0] = neural;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(freshWrapper, "ping"));
        assertFalse(NeuralHostManager.hasActiveHost(ALICE));
        // Rewear.
        slot.stack = neural;
        alice.inventory.mainInventory[0] = null;
        NeuralHostManager.scan(Collections.singletonList(alice));
        host = NeuralHostManager.getActiveHost(ALICE);
        ILuaObject unwearHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(PeripheralBayModuleDefinition.ID, computer);
        ILuaObject unwearWrapper = (ILuaObject) call(unwearHandle, "wrap", 1.0D);
        assertNotNull(unwearWrapper);

        // Config disable via denylist.
        Config.neuralModuleDenylist = new String[] { PeripheralBayModuleDefinition.ID };
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(unwearWrapper, "ping"));
        assertNull(
            NeuralHostManager.getActiveHost(ALICE)
                .getModule(PeripheralBayModuleDefinition.ID, computer));
        Config.neuralModuleDenylist = new String[0];
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject afterConfigHandle = NeuralHostManager.getActiveHost(ALICE)
            .getModule(PeripheralBayModuleDefinition.ID, computer);
        ILuaObject afterConfigWrapper = (ILuaObject) call(afterConfigHandle, "wrap", 1.0D);

        // Owner change.
        NeuralNbt.setOwner(neural, BOB);
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(afterConfigWrapper, "ping"));
        NeuralNbt.setOwner(neural, ALICE);
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject afterOwnerWrapper = (ILuaObject) call(
            NeuralHostManager.getActiveHost(ALICE)
                .getModule(PeripheralBayModuleDefinition.ID, computer),
            "wrap",
            1.0D);

        // Dimension change.
        alice.worldObj = world(1);
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(afterOwnerWrapper, "ping"));
        ILuaObject afterDimensionWrapper = (ILuaObject) call(
            NeuralHostManager.getActiveHost(ALICE)
                .getModule(PeripheralBayModuleDefinition.ID, computer),
            "wrap",
            1.0D);

        // Death.
        alice.isDead = true;
        NeuralHostManager.scan(Collections.singletonList(alice));
        assertThrows(LuaException.class, () -> call(afterDimensionWrapper, "ping"));
        alice.isDead = false;
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject afterDeathWrapper = (ILuaObject) call(
            NeuralHostManager.getActiveHost(ALICE)
                .getModule(PeripheralBayModuleDefinition.ID, computer),
            "wrap",
            1.0D);

        // Logout.
        NeuralHostManager.setPlayerSourceForTest(Collections::emptyList);
        NeuralHostManager.scan(Collections.emptyList());
        assertThrows(LuaException.class, () -> call(afterDeathWrapper, "ping"));
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(alice));
        NeuralHostManager.scan(Collections.singletonList(alice));
        ILuaObject afterLogoutWrapper = (ILuaObject) call(
            NeuralHostManager.getActiveHost(ALICE)
                .getModule(PeripheralBayModuleDefinition.ID, computer),
            "wrap",
            1.0D);

        // Server stop/reset.
        NeuralHostManager.resetForTest();
        assertThrows(LuaException.class, () -> call(afterLogoutWrapper, "ping"));
        assertNotNull(NeuralModuleStorage.find(neural, PeripheralBayModuleDefinition.ID));
        assertEquals(
            1,
            PeripheralBayStorage.size(NeuralModuleStorage.getStack(neural, PeripheralBayModuleDefinition.ID)));
    }

    private PeripheralBayTarget activate(ItemStack bayStack) {
        TestContext context = context(bayStack, ALICE);
        return activate(context);
    }

    private PeripheralBayTarget activate(TestContext context) {
        PeripheralBayTarget target = new PeripheralBayTarget(context);
        target.onActivate(context);
        return target;
    }

    private TestContext context(ItemStack moduleStack, UUID owner) {
        World world = world(0);
        UUID hostId = UUID.randomUUID();
        NeuralComputer computer = new NeuralComputer(world, 100, "bay", 1, hostId, owner);
        PlayerNeuralHost host = new PlayerNeuralHost(owner, hostId, 100, "Alice");
        host.attachComputer(computer);
        return new TestContext(world, host, computer, owner, moduleStack);
    }

    private static Object call(ILuaObject object, String method, Object... args) throws Exception {
        List<String> names = Arrays.asList(object.getMethodNames());
        int index = names.indexOf(method);
        assertTrue(index >= 0, "missing method " + method);
        Object result = object.callMethod(mock(ILuaContext.class), index, args);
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

    private static World world(int dimension) {
        return world(dimension, false);
    }

    private static World world(int dimension, boolean remote) {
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
        world.isRemote = remote;
        return world;
    }

    private static World world(boolean remote) {
        return world(0, remote);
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

    private static final class TestContext implements NeuralModuleContext {

        private World world;
        private final PlayerNeuralHost host;
        private final NeuralComputer computer;
        private final UUID owner;
        private ItemStack moduleStack;
        private boolean active = true;
        private int updateCount;

        TestContext(World world, PlayerNeuralHost host, NeuralComputer computer, UUID owner, ItemStack moduleStack) {
            this.world = world;
            this.host = host;
            this.computer = computer;
            this.owner = owner;
            this.moduleStack = moduleStack == null ? null : moduleStack.copy();
        }

        void setModuleStackForTest(ItemStack stack) {
            this.moduleStack = stack == null ? null : stack.copy();
        }

        @Override
        public NeuralHost getHost() {
            return active ? host : null;
        }

        @Override
        public String getModuleId() {
            return PeripheralBayModuleDefinition.ID;
        }

        @Override
        public String getOwnerId() {
            return active ? owner.toString() : null;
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
        public ItemStack getModuleStack() {
            return active && moduleStack != null ? moduleStack.copy() : null;
        }

        @Override
        public boolean updateModuleStack(ItemStack stack) {
            if (!active || stack == null) {
                return false;
            }
            this.moduleStack = stack.copy();
            updateCount++;
            return true;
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
