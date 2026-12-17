package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;
import dan200.computercraft.shared.network.ComputerCraftPacket;

class NeuralComputerSecurityTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-1111-2222-3333-444444444444");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-1111-2222-3333-444444444444");

    private final TestSlot slot = new TestSlot();
    private final List<EntityPlayerMP> stateSends = new ArrayList<>();
    private final List<EntityPlayerMP> deleteSends = new ArrayList<>();
    private ServerComputerRegistry previousRegistry;
    private boolean oldEnabled;
    private boolean oldAudit;

    @BeforeEach
    void setUp() {
        oldEnabled = Config.neuralEnabled;
        oldAudit = Config.neuralAuditLog;
        Config.neuralEnabled = true;
        Config.neuralAuditLog = false;
        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        NeuralHostManager.resetForTest();
        NeuralComputer.setPacketSenderForTest(new NeuralComputer.PacketSender() {

            @Override
            public void sendState(NeuralComputer computer, EntityPlayerMP owner) {
                stateSends.add(owner);
            }

            @Override
            public void sendDelete(NeuralComputer computer, EntityPlayerMP owner) {
                deleteSends.add(owner);
            }
        });
        NeuralSlots.setActive(slot);
        NeuralHostManager.setComputerIdAllocatorForTest(world -> 1234);
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralComputer.resetPacketSenderForTest();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        NeuralSlots.resetForTest();
        AdapterRegistry.clear();
        Config.neuralEnabled = oldEnabled;
        Config.neuralAuditLog = oldAudit;
    }

    @Test
    void stateAndDeleteBroadcastsAreOwnerOnly() {
        World world = world();
        EntityPlayerMP owner = player(ALICE, world);
        EntityPlayerMP stranger = player(BOB, world);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));

        NeuralHostManager.scan(Collections.singletonList(owner));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        assertNotNull(computer);
        assertEquals(Collections.singletonList(owner), stateSends);

        stateSends.clear();
        computer.broadcastState();
        assertEquals(Collections.singletonList(owner), stateSends);
        assertFalse(stateSends.contains(stranger));

        stateSends.clear();
        computer.sendState(stranger);
        assertTrue(stateSends.isEmpty());
        computer.sendState(owner);
        assertEquals(Collections.singletonList(owner), stateSends);

        deleteSends.clear();
        computer.broadcastDelete();
        assertEquals(Collections.singletonList(owner), deleteSends);
        assertFalse(deleteSends.contains(stranger));
    }

    @Test
    void strangerPacketsAreDeniedAndDoNotChangeState() {
        World world = world();
        EntityPlayerMP owner = player(ALICE, world);
        EntityPlayerMP stranger = player(BOB, world);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.scan(Collections.singletonList(owner));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);

        ComputerCraftPacket setLabel = new ComputerCraftPacket();
        setLabel.m_packetType = ComputerCraftPacket.SetLabel;
        setLabel.m_dataString = new String[] { "OwnerOnly" };
        computer.handlePacket(setLabel, stranger);
        assertNull(computer.getLabel());
        assertFalse(NeuralHostManager.isAuthorizedOwner(computer, stranger));

        computer.handlePacket(setLabel, owner);
        assertEquals("OwnerOnly", computer.getLabel());
        assertTrue(NeuralHostManager.isAuthorizedOwner(computer, owner));
        assertSame(owner, NeuralHostManager.activeOwnerFor(computer));
    }

    @Test
    void liveApiUsesRegisteredPlayerHostAndReportsUnboundGlasses() {
        AdapterRegistry.clear();
        AdapterRegistry.register(new NeuralHostAdapter());
        World world = world();
        EntityPlayerMP owner = player(ALICE, world);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.scan(Collections.singletonList(owner));
        NeuralComputer computer = NeuralHostManager.getActiveComputer(ALICE);
        PlayerNeuralHost host = NeuralHostManager.getActiveHost(ALICE);

        assertSame(host, NeuralHosts.get(computer.getID()));
        assertTrue(host.isWorn());
        assertFalse(host.isBoundToGlasses());
        assertNull(host.getBoundGlassesTerminal());
        assertEquals(
            Boolean.FALSE,
            host.getCapabilities()
                .get("glasses"));
        assertEquals("OwnerOnly", host.setLabel("OwnerOnly"));
        assertEquals("OwnerOnly", computer.getLabel());
        assertEquals("OwnerOnly", NeuralNbt.getLabel(stack));
        assertEquals(NeuralHost.class, new NeuralHostAdapter().getTargetClass());
        IComputerAccess access = mock(IComputerAccess.class);
        when(access.getID()).thenReturn(computer.getID());
        NeuralComputerApi api = new NeuralComputerApi(access);
        assertTrue(
            Arrays.asList(api.getMethodNames())
                .contains("getComputerId"));
        assertTrue(
            Arrays.asList(api.getMethodNames())
                .contains("getOwner"));
    }

    @Test
    void deactivationBroadcastsDeleteOnlyToOwner() {
        World world = world();
        EntityPlayerMP owner = player(ALICE, world);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        slot.setStack(stack);
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.scan(Collections.singletonList(owner));
        deleteSends.clear();
        slot.setStack(null);
        NeuralHostManager.scan(Collections.emptyList());
        assertEquals(Collections.singletonList(owner), deleteSends);
    }

    private static World world() {
        World world = mock(World.class);
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = 0;
        try {
            Field field = World.class.getDeclaredField("provider");
            field.setAccessible(true);
            field.set(world, provider);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not set test world provider", e);
        }
        return world;
    }

    private static EntityPlayerMP player(UUID uuid, World world) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.isEntityAlive()).thenReturn(true);
        player.worldObj = world;
        player.inventory = mock(InventoryPlayer.class);
        player.inventory.mainInventory = new ItemStack[36];
        player.inventory.armorInventory = new ItemStack[4];
        player.isDead = false;
        return player;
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
    }
}
