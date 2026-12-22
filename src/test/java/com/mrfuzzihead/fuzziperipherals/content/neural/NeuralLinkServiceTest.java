package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.entity.Entity;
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
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ServerComputerRegistry;

class NeuralLinkServiceTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private final AtomicInteger nextComputerId = new AtomicInteger(1000);

    private ServerComputerRegistry previousRegistry;
    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldDocs;
    private boolean oldAudit;
    private boolean oldLinkEnabled;
    private int oldLinkMaxEndpoints;
    private float oldLinkPairRange;
    private int oldMaxModules;
    private int oldMaxDataBytes;
    private String[] oldAllowlist;
    private String[] oldDenylist;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldDocs = Config.docsEnabled;
        oldAudit = Config.neuralAuditLog;
        oldLinkEnabled = Config.neuralLinkEnabled;
        oldLinkMaxEndpoints = Config.neuralLinkMaxEndpoints;
        oldLinkPairRange = Config.neuralLinkPairRange;
        oldMaxModules = Config.neuralMaxModules;
        oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        oldAllowlist = Config.neuralModuleAllowlist;
        oldDenylist = Config.neuralModuleDenylist;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.docsEnabled = false;
        Config.neuralAuditLog = false;
        Config.neuralLinkEnabled = true;
        Config.neuralLinkMaxEndpoints = 8;
        Config.neuralLinkPairRange = 8.0F;
        Config.neuralMaxModules = 5;
        Config.neuralMaxModuleDataBytes = 4096;
        Config.neuralModuleAllowlist = new String[0];
        Config.neuralModuleDenylist = new String[0];
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
        NeuralLinkModuleDefinition.register();
        previousRegistry = ComputerCraft.serverComputerRegistry;
        ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
        NeuralHostManager.resetForTest();
        NeuralHostManager.setComputerIdAllocatorForTest(world -> nextComputerId.getAndIncrement());
        NeuralMobTerminalService.reset();
        NeuralLinkService.resetForTest();
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralMobTerminalService.reset();
        NeuralLinkService.resetForTest();
        NeuralSlots.resetForTest();
        BaublesNeuralCompat.resetForTest();
        AdapterRegistry.clear();
        NeuralModuleRegistry.reset();
        ComputerCraft.serverComputerRegistry = previousRegistry;
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.docsEnabled = oldDocs;
        Config.neuralAuditLog = oldAudit;
        Config.neuralLinkEnabled = oldLinkEnabled;
        Config.neuralLinkMaxEndpoints = oldLinkMaxEndpoints;
        Config.neuralLinkPairRange = oldLinkPairRange;
        Config.neuralMaxModules = oldMaxModules;
        Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
        Config.neuralModuleAllowlist = oldAllowlist;
        Config.neuralModuleDenylist = oldDenylist;
    }

    @Test
    void pairPersistsReciprocalRecordsAndOpensRemoteTerminalWithoutConnectorOrRange() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);

        assertTrue(NeuralLinkService.canUseLinks(alice.player));
        assertFalse(Config.neuralDebugConnectorEnabled);
        assertFalse(NeuralMobTerminalService.isConnectorEnabled());
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));

        List<NeuralLinkStorage.LinkRecord> links = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player));
        assertEquals(1, links.size());
        NeuralLinkStorage.LinkRecord link = links.get(0);
        assertEquals(pig.entity.getUniqueID(), link.getEndpointUuid());
        assertEquals(
            NeuralHostManager.getActiveMobHost(pig.entity)
                .getHostUuid(),
            link.getEndpointHostId());
        assertEquals("Pig", link.getName());

        NeuralModuleStorage.getData(NeuralSlots.worn(alice.player), NeuralLinkModuleDefinition.ID);
        NeuralLinkStorage.EndpointRecord endpoint = NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pig.entity));
        assertNotNull(endpoint);
        assertEquals(link.getLinkId(), endpoint.getLinkId());
        assertEquals(ALICE, endpoint.getControllerOwner());
        assertEquals(NeuralNbt.getHostId(NeuralSlots.worn(alice.player)), endpoint.getControllerHostId());

        NeuralLinkSnapshot snapshot = NeuralLinkService.buildSnapshot(alice.player);
        assertEquals(1, snapshot.getRevision());
        assertEquals(
            1,
            snapshot.getLinkedHosts()
                .size());
        assertEquals(
            NeuralLinkSnapshot.STATUS_READY,
            snapshot.getLinkedHosts()
                .get(0)
                .getStatus());
        assertEquals(
            0,
            snapshot.getNearbyHosts()
                .size());

        alice.distance.set(1000000.0D);
        when(alice.player.getCurrentEquippedItem()).thenReturn(null);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));

        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertNotNull(computer);
        int expectedInstance = computer.getInstanceID();
        int expectedComputerId = computer.getID();
        int expectedEntityId = pig.entity.getEntityId();
        verify(alice.player).openGui(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.eq(NeuralMobTerminalService.GUI_ID),
            org.mockito.ArgumentMatchers.eq(fixture.world),
            org.mockito.ArgumentMatchers.eq(expectedInstance),
            org.mockito.ArgumentMatchers.eq(expectedComputerId),
            org.mockito.ArgumentMatchers.eq(expectedEntityId));

        ContainerMobNeuralComputer container = NeuralMobTerminalService
            .createServerContainer(alice.player, computer.getInstanceID(), computer.getID(), pig.entity.getEntityId());
        assertNotNull(container);
        alice.player.openContainer = container;
        assertTrue(container.canInteractWith(alice.player));
        assertTrue(NeuralMobTerminalService.isViewing(alice.player, computer));
        assertTrue(NeuralMobTerminalService.isAuthorizedPacketSender(alice.player, computer));
        assertTrue(NeuralHostManager.isAuthorizedPacketSender(computer, alice.player));
        assertEquals(alice.player, NeuralHostManager.activeOwnerFor(computer));

        FuzziGuiHandler handler = new FuzziGuiHandler();
        Object linksGuiContainer = handler
            .getServerGuiElement(NeuralLinkService.GUI_ID, alice.player, fixture.world, 0, 0, 0);
        assertTrue(linksGuiContainer instanceof ContainerNeuralLinks);
        assertTrue(((ContainerNeuralLinks) linksGuiContainer).canInteractWith(alice.player));
        EntityPlayerMP foreign = mock(EntityPlayerMP.class);
        when(foreign.getUniqueID()).thenReturn(UUID.randomUUID());
        when(foreign.isEntityAlive()).thenReturn(true);
        foreign.worldObj = fixture.world;
        assertNull(handler.getServerGuiElement(NeuralLinkService.GUI_ID, foreign, fixture.world, 0, 0, 0));

        container.onContainerClosed(alice.player);
        alice.player.openContainer = null;
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));
    }

    @Test
    void pairRejectsForeignOwnerOutOfRangeMissingModulesAndFullCapacity() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);

        FixtureHost bob = fixture.bob;
        assertTrue(NeuralLinkService.canUseLinks(bob.player));

        assertFalse(NeuralLinkService.pair(bob.player, pig.entity.getEntityId()));
        assertTrue(
            NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
                .isEmpty());
        assertNull(NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pig.entity)));

        alice.distance.set(81.0D);
        assertFalse(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        alice.distance.set(4.0D);

        FixtureHost noModuleMob = fixture.addMob(UUID.randomUUID(), 43, "Sheep", ALICE, false);
        fixture.rescan();
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        assertFalse(NeuralLinkService.pair(alice.player, noModuleMob.entity.getEntityId()));

        Config.neuralLinkMaxEndpoints = 1;
        FixtureHost secondMob = fixture.addMob(UUID.randomUUID(), 44, "Cow", ALICE, true);
        fixture.rescan();
        assertFalse(NeuralLinkService.pair(alice.player, secondMob.entity.getEntityId()));
        assertEquals(
            1,
            NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
                .size());

        NeuralModuleStorage.remove(NeuralSlots.worn(alice.player), NeuralLinkModuleDefinition.ID);
        fixture.rescan();
        assertFalse(NeuralLinkService.canUseLinks(alice.player));
        assertFalse(NeuralLinkService.pair(alice.player, secondMob.entity.getEntityId()));
    }

    @Test
    void snapshotReportsReadinessAndUnpairClearsBothEndsAndClosesSession() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        NeuralLinkStorage.LinkRecord link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        ContainerMobNeuralComputer container = NeuralMobTerminalService
            .createServerContainer(alice.player, computer.getInstanceID(), computer.getID(), pig.entity.getEntityId());
        assertNotNull(container);
        alice.player.openContainer = container;

        assertTrue(NeuralLinkService.unpair(alice.player, link.getLinkId()));
        verify(alice.player).closeContainer();
        alice.player.openContainer = null;
        assertTrue(
            NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
                .isEmpty());
        assertNull(NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pig.entity)));
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));
        assertFalse(container.canInteractWith(alice.player));

        NeuralLinkSnapshot snapshot = NeuralLinkService.buildSnapshot(alice.player);
        assertTrue(
            snapshot.getLinkedHosts()
                .isEmpty());
        assertEquals(
            1,
            snapshot.getNearbyHosts()
                .size());
        assertEquals(
            pig.entity.getEntityId(),
            snapshot.getNearbyHosts()
                .get(0)
                .getEntityId());

        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        fixture.world.loadedEntityList.remove(pig.entity);
        NeuralLinkSnapshot unloaded = NeuralLinkService.buildSnapshot(alice.player);
        assertEquals(
            1,
            unloaded.getLinkedHosts()
                .size());
        assertEquals(
            NeuralLinkSnapshot.STATUS_UNLOADED,
            unloaded.getLinkedHosts()
                .get(0)
                .getStatus());
        assertEquals(
            0,
            unloaded.getLinkedHosts()
                .get(0)
                .getEntityId());
    }

    @Test
    void remoteSessionClosesOnModuleRemovalUnwearEndpointRemovalUnloadAndDeath() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        NeuralLinkStorage.LinkRecord link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(pig.entity);

        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        assertTrue(NeuralMobTerminalService.isViewing(alice.player, computer));

        // Endpoint module removal invalidates only the endpoint module and closes remote sessions immediately.
        MobNeuralHost liveMobHost = NeuralHostManager.getActiveMobHost(pig.entity);
        assertTrue(NeuralModuleStorage.remove(liveMobHost.getLiveStack(), NeuralLinkModuleDefinition.ID));
        liveMobHost.persistStack();
        fixture.rescan();
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));
        assertTrue(NeuralHostManager.hasActiveMobHost(pig.entity.getUniqueID()));

        // Repair the link, then unwear controller and verify the session closes.
        assertFalse(NeuralLinkStorage.hasPhysicalModule(liveMobHost.getLiveStack()));
        assertTrue(
            NeuralModuleStorage.install(
                liveMobHost.getLiveStack(),
                NeuralLinkModuleDefinition.ID,
                TestNeuralModuleItems.neuralLinkStack(),
                null));
        liveMobHost.persistStack();
        fixture.slot.put(ALICE, interfaceStack(ALICE, "Alice", true));
        fixture.rescan();
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        fixture.slot.remove(ALICE);
        fixture.rescan();
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));

        // Pair again with fresh worn and active endpoint, then unload the mob host.
        fixture.slot.put(ALICE, interfaceStack(ALICE, "Alice", true));
        fixture.rescan();
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        fixture.setMobSource(Collections.<Entity>emptyList());
        NeuralHostManager.scan(Collections.singletonList(alice.player));
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));

        // Reload the mob and pair again, then kill it.
        fixture.mobSource = null;
        fixture.rescan();
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        pig.entity.isDead = true;
        fixture.rescan();
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));
    }

    @Test
    void remoteSessionClosesOnDeathLogoutDimensionAndConfigDisable() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);

        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        NeuralLinkStorage.LinkRecord link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        assertTrue(NeuralMobTerminalService.isViewing(alice.player, computer));

        // Config disable closes all sessions and invalidates the GUI container.
        Config.neuralEnabled = false;
        NeuralHostManager.tick();
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));
        Config.neuralEnabled = true;

        // Rebuild fixture state and test owner logout / death / dimension.
        fixture.dispose();
        fixture = fixture();
        alice = fixture.alice;
        pig = fixture.mobs.get(0);
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        fixture.setPlayerSource(Collections.<EntityPlayer>emptyList());
        NeuralHostManager.scan(Collections.<EntityPlayer>emptyList());
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));

        fixture.setPlayerSource(Collections.<EntityPlayer>singletonList(alice.player));
        fixture.rescan();
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        alice.player.isDead = true;
        fixture.rescan();
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));
        alice.player.isDead = false;

        fixture.rescan();
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        assertTrue(NeuralMobTerminalService.isViewing(alice.player, computer));
        fixture.world = world(1);
        alice.player.worldObj = fixture.world;
        fixture.world.loadedEntityList.add(pig.entity);
        pig.entity.worldObj = fixture.world;
        fixture.rescan();
        assertFalse(
            NeuralMobTerminalService.isViewing(alice.player, NeuralHostManager.getActiveMobComputer(pig.entity)));
    }

    @Test
    void multipleHostsAreListedUnpairedIndependentlyAndOptOutGateClosesRemoteSessions() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);
        FixtureHost cow = fixture.addMob(UUID.randomUUID(), 43, "Cow", ALICE, true);
        fixture.mobSource = null;
        fixture.rescan();

        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        assertTrue(NeuralLinkService.pair(alice.player, cow.entity.getEntityId()));

        NeuralLinkSnapshot snapshot = NeuralLinkService.buildSnapshot(alice.player);
        assertEquals(
            2,
            snapshot.getLinkedHosts()
                .size());
        assertEquals(
            "Pig",
            snapshot.getLinkedHosts()
                .get(0)
                .getName());
        assertEquals(
            "Cow",
            snapshot.getLinkedHosts()
                .get(1)
                .getName());
        assertTrue(
            snapshot.getNearbyHosts()
                .isEmpty());

        NeuralLinkStorage.LinkRecord pigLink = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .stream()
            .filter(
                record -> pig.entity.getUniqueID()
                    .equals(record.getEndpointUuid()))
            .findFirst()
            .orElse(null);
        assertNotNull(pigLink);
        NeuralLinkStorage.LinkRecord cowLink = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .stream()
            .filter(
                record -> cow.entity.getUniqueID()
                    .equals(record.getEndpointUuid()))
            .findFirst()
            .orElse(null);
        assertNotNull(cowLink);

        NeuralComputer cowComputer = NeuralHostManager.getActiveMobComputer(cow.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, cowLink.getLinkId()));
        assertTrue(NeuralMobTerminalService.isViewing(alice.player, cowComputer));

        Config.neuralLinkEnabled = false;
        NeuralHostManager.tick();
        assertFalse(NeuralLinkService.canUseLinks(alice.player));
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, cowComputer));
        assertFalse(NeuralMobTerminalService.openRemoteTerminal(alice.player, cowLink.getLinkId()));

        Config.neuralLinkEnabled = true;
        fixture.mobSource = null;
        fixture.rescan();
        assertTrue(NeuralLinkService.canUseLinks(alice.player));
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, cowLink.getLinkId()));

        assertTrue(NeuralLinkService.unpair(alice.player, pigLink.getLinkId()));
        assertEquals(
            1,
            NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
                .size());
        assertNull(NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pig.entity)));
        assertNotNull(NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(cow.entity)));
        NeuralLinkSnapshot afterUnpair = NeuralLinkService.buildSnapshot(alice.player);
        assertEquals(
            1,
            afterUnpair.getLinkedHosts()
                .size());
        assertEquals(
            "Cow",
            afterUnpair.getLinkedHosts()
                .get(0)
                .getName());
        assertEquals(
            1,
            afterUnpair.getNearbyHosts()
                .size());
        assertEquals(
            pig.entity.getEntityId(),
            afterUnpair.getNearbyHosts()
                .get(0)
                .getEntityId());
        assertTrue(NeuralMobTerminalService.isViewing(alice.player, cowComputer));
    }

    @Test
    void controllerModuleRemovalInvalidatesTheModuleAndClosesTheRemoteSession() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        NeuralLinkStorage.LinkRecord link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(pig.entity);
        assertTrue(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        assertTrue(NeuralMobTerminalService.isViewing(alice.player, computer));

        assertTrue(NeuralModuleStorage.remove(NeuralSlots.worn(alice.player), NeuralLinkModuleDefinition.ID));
        fixture.rescan();
        assertFalse(NeuralLinkService.canUseLinks(alice.player));
        assertFalse(NeuralHostManager.hasModule(NeuralHostManager.getActiveHost(ALICE), NeuralLinkModuleDefinition.ID));
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));
        assertFalse(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
    }

    @Test
    void copiedOrMismatchedRecordDoesNotAuthorizeAccess() {
        Fixture fixture = fixture();
        FixtureHost alice = fixture.alice;
        FixtureHost pig = fixture.mobs.get(0);
        assertTrue(NeuralLinkService.pair(alice.player, pig.entity.getEntityId()));
        NeuralLinkStorage.LinkRecord link = NeuralLinkStorage.readLinks(NeuralSlots.worn(alice.player))
            .get(0);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(pig.entity);

        // Altering the endpoint record so it no longer names the controller host invalidates access.
        MobNeuralHost liveMobHost = NeuralHostManager.getActiveMobHost(pig.entity);
        NeuralLinkStorage.EndpointRecord endpoint = NeuralLinkStorage.readEndpoint(liveMobHost.getLiveStack());
        NeuralLinkStorage.EndpointRecord altered = new NeuralLinkStorage.EndpointRecord(
            endpoint.getLinkId(),
            endpoint.getEndpointHostId(),
            endpoint.getControllerOwner(),
            UUID.randomUUID(),
            endpoint.getControllerComputerId());
        assertTrue(NeuralLinkStorage.writeEndpoint(liveMobHost.getLiveStack(), altered));
        liveMobHost.persistStack();
        assertFalse(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        assertFalse(NeuralMobTerminalService.isViewing(alice.player, computer));

        // Wrong controller host identity (duplicate/old host id) is not authorized.
        ItemStack forged = NeuralSlots.worn(alice.player)
            .copy();
        NeuralNbt.setHostId(forged, UUID.randomUUID());
        fixture.slot.put(ALICE, forged);
        fixture.rescan();
        assertFalse(NeuralMobTerminalService.openRemoteTerminal(alice.player, link.getLinkId()));
        assertFalse(NeuralHostManager.isAuthorizedPacketSender(computer, alice.player));
    }

    private Fixture fixture() {
        NeuralHostManager.resetForTest();
        NeuralMobTerminalService.reset();
        NeuralLinkService.resetForTest();
        NeuralHostManager.setComputerIdAllocatorForTest(world -> nextComputerId.getAndIncrement());
        Fixture fixture = new Fixture();
        fixture.world = world(0);
        fixture.slot = new TestSlot();
        NeuralSlots.setActive(fixture.slot);
        fixture.alice = fixture.addPlayer(ALICE, "Alice", true);
        fixture.bob = fixture.addPlayer(BOB, "Bob", true);
        FixtureHost pig = fixture.addMob(UUID.randomUUID(), 42, "Pig", ALICE, true);
        fixture.setMobSource(Collections.singletonList(pig.entity));
        fixture.rescan();
        assertNotNull(NeuralHostManager.getActiveHost(ALICE));
        assertNotNull(NeuralHostManager.getActiveMobHost(pig.entity));
        return fixture;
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
        return world;
    }

    private static ItemStack interfaceStack(UUID owner, String ownerName, boolean withLinkModule) {
        ItemStack stack = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stack, owner);
        NeuralNbt.setOwnerName(stack, ownerName);
        if (withLinkModule) {
            assertTrue(
                NeuralModuleStorage
                    .install(stack, NeuralLinkModuleDefinition.ID, TestNeuralModuleItems.neuralLinkStack(), null));
        }
        return stack;
    }

    private final class Fixture {

        private World world;
        private TestSlot slot;
        private FixtureHost alice;
        private FixtureHost bob;
        private final List<FixtureHost> players = new ArrayList<>();
        private final List<FixtureHost> mobs = new ArrayList<>();
        private List<? extends Entity> mobSource;

        private FixtureHost addPlayer(UUID uuid, String name, boolean withModule) {
            AtomicReference<Double> distance = new AtomicReference<>(4.0D);
            EntityPlayerMP player = mock(EntityPlayerMP.class);
            when(player.getUniqueID()).thenReturn(uuid);
            when(player.getCommandSenderName()).thenReturn(name);
            when(player.isEntityAlive()).thenReturn(true);
            when(player.getDistanceSqToEntity(org.mockito.ArgumentMatchers.any(Entity.class)))
                .thenAnswer(invocation -> distance.get());
            player.worldObj = world;
            player.isDead = false;
            player.inventory = mock(InventoryPlayer.class);
            player.inventory.mainInventory = new ItemStack[36];
            player.inventory.armorInventory = new ItemStack[4];
            player.inventory.currentItem = 0;
            when(player.getCurrentEquippedItem()).thenReturn(null);
            when(player.getHeldItem()).thenReturn(null);
            FixtureHost host = new FixtureHost(uuid, name, player, distance, null);
            players.add(host);
            if (withModule) {
                slot.put(uuid, interfaceStack(uuid, name, true));
            }
            return host;
        }

        private FixtureHost addMob(UUID uuid, int entityId, String name, UUID owner, boolean withLinkModule) {
            Entity entity = mock(Entity.class);
            entity.worldObj = world;
            entity.isDead = false;
            when(entity.getEntityData()).thenReturn(new NBTTagCompound());
            when(entity.getUniqueID()).thenReturn(uuid);
            when(entity.getEntityId()).thenReturn(entityId);
            when(entity.getCommandSenderName()).thenReturn(name);
            assertTrue(
                MobNeuralSlot.save(entity, interfaceStack(owner, owner == ALICE ? "Alice" : "Bob", withLinkModule)));
            world.loadedEntityList.add(entity);
            when(world.getEntityByID(entityId)).thenReturn(entity);
            FixtureHost host = new FixtureHost(null, name, null, null, entity);
            mobs.add(host);
            return host;
        }

        private void setMobSource(List<? extends Entity> entities) {
            mobSource = entities;
            List<Entity> copy = entities == null ? new ArrayList<Entity>() : new ArrayList<>(entities);
            NeuralHostManager.setMobSourceForTest(() -> copy);
        }

        private void setPlayerSource(List<? extends EntityPlayer> source) {
            NeuralHostManager.setPlayerSourceForTest(() -> source);
        }

        private void rescan() {
            List<EntityPlayer> online = new ArrayList<>();
            for (FixtureHost host : players) {
                online.add(host.player);
            }
            List<Entity> loaded = new ArrayList<>();
            if (mobSource != null) {
                for (Entity entity : mobSource) {
                    loaded.add(entity);
                }
            } else {
                for (FixtureHost host : mobs) {
                    loaded.add(host.entity);
                }
            }
            NeuralHostManager.setPlayerSourceForTest(() -> online);
            NeuralHostManager.setMobSourceForTest(() -> loaded);
            NeuralHostManager.scanMobs(loaded, online);
        }

        private void dispose() {
            NeuralHostManager.resetForTest();
            NeuralMobTerminalService.reset();
            ComputerCraft.serverComputerRegistry = new ServerComputerRegistry();
            players.clear();
            mobs.clear();
        }
    }

    private static final class FixtureHost {

        private final UUID uuid;
        private final String name;
        private final EntityPlayerMP player;
        private final AtomicReference<Double> distance;
        private final Entity entity;

        private FixtureHost(UUID uuid, String name, EntityPlayerMP player, AtomicReference<Double> distance,
            Entity entity) {
            this.uuid = uuid;
            this.name = name;
            this.player = player;
            this.distance = distance;
            this.entity = entity;
        }
    }

    private static final class TestSlot implements NeuralSlot {

        private final Map<UUID, ItemStack> stacks = new HashMap<>();

        private void put(UUID uuid, ItemStack stack) {
            stacks.put(uuid, stack);
        }

        private void remove(UUID uuid) {
            stacks.remove(uuid);
        }

        @Override
        public ItemStack get(EntityPlayer player) {
            return player == null || player.getUniqueID() == null ? null : stacks.get(player.getUniqueID());
        }

        @Override
        public void set(EntityPlayer player, ItemStack stack) {
            if (player != null && player.getUniqueID() != null) {
                stacks.put(player.getUniqueID(), stack);
            }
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
