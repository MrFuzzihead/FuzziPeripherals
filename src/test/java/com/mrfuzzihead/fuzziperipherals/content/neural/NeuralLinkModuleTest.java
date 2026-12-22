package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.EntityLiving;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.MethodComposer;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralLinkModuleTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID LINK_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ENDPOINT_UUID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID ENDPOINT_HOST = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID CONTROLLER_HOST = UUID.fromString("44444444-4444-4444-4444-444444444444");

    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldDocs;
    private boolean oldLinkEnabled;
    private int oldMaxModules;
    private int oldMaxDataBytes;
    private String[] oldAllowlist;
    private String[] oldDenylist;
    private ServerComputerRegistry previousRegistry;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldDocs = Config.docsEnabled;
        oldLinkEnabled = Config.neuralLinkEnabled;
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.docsEnabled = false;
        Config.neuralLinkEnabled = true;
        Config.neuralMaxModules = 5;
        Config.neuralMaxModuleDataBytes = 4096;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];
        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
        NeuralLinkModuleDefinition.register();
    }

    @AfterEach
    void tearDown() {
        NeuralModuleRegistry.reset();
        AdapterRegistry.clear();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.docsEnabled = oldDocs;
        Config.neuralLinkEnabled = oldLinkEnabled;
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
    }

    @Test
    void registrationIsIdempotentAndAdapterExposesOnlyTwoFixedMethods() throws Exception {
        NeuralLinkModuleDefinition.register();
        NeuralLinkModuleDefinition.register();
        assertEquals(1, NeuralModuleRegistry.size());
        assertTrue(NeuralModuleRegistry.contains(NeuralLinkModuleDefinition.ID));
        assertTrue(AdapterRegistry.isRegistered(NeuralLinkModuleAdapter.SOURCE_ID));
        assertFalse(new NeuralLinkModuleDefinition().isBuiltIn());
        assertEquals(NeuralModuleItems.NEURAL_LINK_MODULE_ID, NeuralLinkModuleDefinition.ID);

        ComposedAdapter composed = MethodComposer.compose(new NeuralLinkModuleAdapter());
        assertEquals(NeuralLinkModuleAdapter.SOURCE_ID, composed.getSourceId());
        assertEquals("neural_link", composed.getType());
        assertEquals(
            Arrays.asList("getLinkCount", "getRole"),
            Arrays.asList(
                composed.getMethods()
                    .getNames()));
        assertEquals(
            2,
            composed.getDocs()
                .size());
        assertEquals(
            Collections.singletonList(ReturnType.STRING.getName()),
            composed.getDocs()
                .stream()
                .filter(doc -> "getRole".equals(doc.getName()))
                .findFirst()
                .get()
                .getReturnTypes());
        assertEquals(
            Collections.singletonList(ReturnType.NUMBER.getName()),
            composed.getDocs()
                .stream()
                .filter(doc -> "getLinkCount".equals(doc.getName()))
                .findFirst()
                .get()
                .getReturnTypes());

        World world = world(0);
        PlayerNeuralHost host = playerHost(world, 1000);
        TestContext context = new TestContext(host, host.getComputer(), world, ALICE.toString(), neuralLinkModule());
        NeuralLinkModuleTarget target = activate(context);
        IPeripheral peripheral = AdapterRegistry.peripheralFor(target, 2);
        assertNotNull(peripheral);
        assertEquals("neural_link", peripheral.getType());
        assertEquals(Arrays.asList("getLinkCount", "getRole"), Arrays.asList(peripheral.getMethodNames()));
    }

    @Test
    void playerSupportChecksConfigsContextIdentityAndPhysicalModule() {
        World world = world(0);
        PlayerNeuralHost host = playerHost(world, 1000);
        TestContext context = new TestContext(host, host.getComputer(), world, ALICE.toString(), neuralLinkModule());
        NeuralLinkModuleDefinition definition = new NeuralLinkModuleDefinition();
        assertTrue(definition.isSupported(context), "empty valid module data activates");

        for (int gate = 0; gate < 4; gate++) {
            Config.coreEnabled = true;
            Config.adaptersEnabled = true;
            Config.neuralEnabled = true;
            Config.neuralLinkEnabled = true;
            if (gate == 0) {
                Config.coreEnabled = false;
            } else if (gate == 1) {
                Config.adaptersEnabled = false;
            } else if (gate == 2) {
                Config.neuralEnabled = false;
            } else {
                Config.neuralLinkEnabled = false;
            }
            assertFalse(definition.isSupported(context), "gate " + gate + " must disable support");
        }
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralLinkEnabled = true;

        assertFalse(definition.isSupported(null));
        assertFalse(
            definition
                .isSupported(new TestContext(host, host.getComputer(), world, ALICE.toString(), neuralLinkModule()) {

                    @Override
                    public boolean isActive() {
                        return false;
                    }
                }));
        assertFalse(definition.isSupported(new TestContext(host, host.getComputer(), world, null, neuralLinkModule())));
        assertFalse(
            definition
                .isSupported(new TestContext(host, host.getComputer(), null, ALICE.toString(), neuralLinkModule())));
        assertFalse(definition.isSupported(new TestContext(host, null, world, ALICE.toString(), neuralLinkModule())));
        assertFalse(definition.isSupported(new TestContext(host, host.getComputer(), world, ALICE.toString(), null)));
        assertFalse(
            definition.isSupported(
                new TestContext(
                    host,
                    host.getComputer(),
                    world,
                    ALICE.toString(),
                    TestNeuralModuleItems.neuralControlStack())));
        ItemStack twoSize = neuralLinkModule();
        twoSize.stackSize = 2;
        assertFalse(
            definition.isSupported(new TestContext(host, host.getComputer(), world, ALICE.toString(), twoSize)));

        PlayerNeuralHost inactive = playerHost(world, 1001);
        inactive.markInactive();
        assertFalse(
            definition.isSupported(
                new TestContext(inactive, inactive.getComputer(), world, ALICE.toString(), neuralLinkModule())));
    }

    @Test
    void mobSupportChecksActiveAliveWorldAndOwner() {
        World world = world(0);
        EntityLiving entity = mob(world);
        MobNeuralHost host = mobHost(world, entity, ALICE, 2000);
        TestContext context = new TestContext(host, host.getComputer(), world, ALICE.toString(), neuralLinkModule());
        NeuralLinkModuleDefinition definition = new NeuralLinkModuleDefinition();
        assertTrue(definition.isSupported(context));

        assertFalse(
            definition
                .isSupported(new TestContext(host, host.getComputer(), world, BOB.toString(), neuralLinkModule())),
            "mob owner must match context owner");
        assertFalse(
            definition
                .isSupported(new TestContext(host, host.getComputer(), world(1), ALICE.toString(), neuralLinkModule())),
            "mob world must match context world");

        entity.isDead = true;
        assertFalse(definition.isSupported(context));
        entity.isDead = false;
        assertTrue(definition.isSupported(context));

        MobNeuralHost inactive = mobHost(world, mob(world), ALICE, 2001);
        inactive.markInactive();
        assertFalse(
            definition.isSupported(
                new TestContext(inactive, inactive.getComputer(), world, ALICE.toString(), neuralLinkModule())));
    }

    @Test
    void controllerRoleAndLinkCountReadLiveContextData() throws Exception {
        World world = world(0);
        PlayerNeuralHost host = playerHost(world, 1000);
        TestContext context = new TestContext(host, host.getComputer(), world, ALICE.toString(), neuralLinkModule());
        NeuralLinkModuleTarget target = activate(context);

        assertEquals("controller", target.getRole());
        assertEquals(0, target.getLinkCount());

        NBTTagCompound linksData = NeuralLinkStorage.encodeLinks(
            Arrays.asList(
                new NeuralLinkStorage.LinkRecord(LINK_ID, ENDPOINT_UUID, ENDPOINT_HOST, 55, "Cow"),
                new NeuralLinkStorage.LinkRecord(
                    UUID.fromString("55555555-5555-5555-5555-555555555555"),
                    UUID.fromString("66666666-6666-6666-6666-666666666666"),
                    UUID.fromString("77777777-7777-7777-7777-777777777777"),
                    56,
                    "Sheep")));
        context.setDataForTest(linksData);
        assertEquals(2, target.getLinkCount());

        NBTTagCompound unsupported = new NBTTagCompound();
        unsupported.setInteger(NeuralLinkStorage.SCHEMA_TAG, 2);
        context.setDataForTest(unsupported);
        assertEquals(0, target.getLinkCount());
        context.setDataForTest(null);
        assertEquals(0, target.getLinkCount());

        context.setDataForTest(
            NeuralLinkStorage.encodeEndpoint(
                new NeuralLinkStorage.EndpointRecord(LINK_ID, ENDPOINT_HOST, ALICE, CONTROLLER_HOST, 55)));
        assertEquals(0, target.getLinkCount(), "controller link count ignores endpoint-shaped data");

        context.deactivate();
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);

        TestContext reactivated = new TestContext(
            host,
            host.getComputer(),
            world,
            ALICE.toString(),
            neuralLinkModule());
        target.onActivate(reactivated);
        assertEquals("controller", target.getRole());
        reactivated.setModuleStackForTest(TestNeuralModuleItems.neuralControlStack());
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);

        TestContext configContext = new TestContext(
            host,
            host.getComputer(),
            world,
            ALICE.toString(),
            neuralLinkModule());
        target.onActivate(configContext);
        Config.neuralLinkEnabled = false;
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);
        Config.neuralLinkEnabled = true;

        target.onInvalidate(configContext, NeuralModuleInvalidationReason.DISABLED);
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);

        TestContext wrongHostContext = new TestContext(
            mock(NeuralHost.class),
            host.getComputer(),
            world,
            ALICE.toString(),
            neuralLinkModule());
        target.onActivate(wrongHostContext);
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);
    }

    @Test
    void endpointRoleAndLinkCountReadLiveContextData() throws Exception {
        World world = world(0);
        EntityLiving entity = mob(world);
        MobNeuralHost host = mobHost(world, entity, ALICE, 2000);
        TestContext context = new TestContext(host, host.getComputer(), world, ALICE.toString(), neuralLinkModule());
        NeuralLinkModuleTarget target = activate(context);

        assertEquals("endpoint", target.getRole());
        assertEquals(0, target.getLinkCount());

        NBTTagCompound endpointData = NeuralLinkStorage
            .encodeEndpoint(new NeuralLinkStorage.EndpointRecord(LINK_ID, ENDPOINT_HOST, ALICE, CONTROLLER_HOST, 1000));
        context.setDataForTest(endpointData);
        assertEquals(1, target.getLinkCount());

        NBTTagCompound malformed = new NBTTagCompound();
        malformed.setInteger(NeuralLinkStorage.SCHEMA_TAG, 1);
        malformed.setString(NeuralLinkStorage.ENDPOINT_TAG, "bad");
        context.setDataForTest(malformed);
        assertEquals(0, target.getLinkCount());

        context.setDataForTest(
            NeuralLinkStorage.encodeLinks(
                Collections.singletonList(
                    new NeuralLinkStorage.LinkRecord(LINK_ID, ENDPOINT_UUID, ENDPOINT_HOST, 55, "Cow"))));
        assertEquals(0, target.getLinkCount(), "endpoint link count ignores controller link data");

        context.deactivate();
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);

        target.onInvalidate(context, NeuralModuleInvalidationReason.REMOVED);
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);
    }

    @Test
    void activateWithInactiveContextLeavesTargetInactive() {
        World world = world(0);
        PlayerNeuralHost host = playerHost(world, 1000);
        TestContext context = new TestContext(host, host.getComputer(), world, ALICE.toString(), neuralLinkModule());
        context.deactivate();
        NeuralLinkModuleTarget target = (NeuralLinkModuleTarget) new NeuralLinkModuleDefinition().createTarget(context);
        target.onActivate(context);
        assertThrows(LuaException.class, target::getRole);
        assertThrows(LuaException.class, target::getLinkCount);
    }

    private NeuralLinkModuleTarget activate(TestContext context) {
        NeuralLinkModuleTarget target = (NeuralLinkModuleTarget) new NeuralLinkModuleDefinition().createTarget(context);
        target.onActivate(context);
        return target;
    }

    private static ItemStack neuralLinkModule() {
        return TestNeuralModuleItems.neuralLinkStack();
    }

    private PlayerNeuralHost playerHost(World world, int computerId) {
        UUID hostId = UUID.randomUUID();
        NeuralComputer computer = new NeuralComputer(world, computerId, "neural_link", 1, hostId, ALICE);
        PlayerNeuralHost host = new PlayerNeuralHost(ALICE, hostId, computerId, "Alice");
        host.attachComputer(computer);
        return host;
    }

    private MobNeuralHost mobHost(World world, EntityLiving entity, UUID owner, int computerId) {
        UUID hostId = UUID.randomUUID();
        NeuralComputer computer = new NeuralComputer(world, computerId, "neural_link", 1, hostId, owner);
        MobNeuralHost host = new MobNeuralHost(owner, "Alice", hostId, computerId, entity, neuralLinkModule());
        host.attachComputer(computer);
        return host;
    }

    private static EntityLiving mob(World world) {
        EntityLiving entity = mock(EntityLiving.class);
        when(entity.getUniqueID()).thenReturn(UUID.randomUUID());
        entity.worldObj = world;
        entity.isDead = false;
        return entity;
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
        return world;
    }

    private static class TestContext implements NeuralModuleContext {

        private final NeuralHost host;
        private final NeuralComputer computer;
        private final World world;
        private final String ownerId;
        private ItemStack moduleStack;
        private NBTTagCompound data;
        private boolean active = true;

        TestContext(NeuralHost host, NeuralComputer computer, World world, String ownerId, ItemStack moduleStack) {
            this.host = host;
            this.computer = computer;
            this.world = world;
            this.ownerId = ownerId;
            this.moduleStack = moduleStack == null ? null : moduleStack.copy();
        }

        void deactivate() {
            active = false;
        }

        void setModuleStackForTest(ItemStack stack) {
            this.moduleStack = stack == null ? null : stack.copy();
        }

        void setDataForTest(NBTTagCompound data) {
            this.data = data == null ? null : (NBTTagCompound) data.copy();
        }

        @Override
        public NeuralHost getHost() {
            return active ? host : null;
        }

        @Override
        public String getModuleId() {
            return NeuralLinkModuleDefinition.ID;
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
        public ItemStack getModuleStack() {
            return active && moduleStack != null ? moduleStack.copy() : null;
        }

        @Override
        public NBTTagCompound getData() {
            return active && data != null ? (NBTTagCompound) data.copy() : null;
        }

        @Override
        public boolean setData(NBTTagCompound data) {
            if (!active) {
                return false;
            }
            this.data = data == null ? null : (NBTTagCompound) data.copy();
            return true;
        }
    }
}
